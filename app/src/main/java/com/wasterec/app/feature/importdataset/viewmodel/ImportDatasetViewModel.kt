package com.wasterec.app.feature.importdataset.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.wasterec.app.feature.importdataset.data.DatasetClass
import com.wasterec.app.manager.DatasetManager
import com.wasterec.app.model.Destination
import com.wasterec.app.model.TrainingModel
import com.wasterec.app.utils.DatasetSeedStore
import com.wasterec.app.utils.DirichletDistribution
import com.wasterec.app.utils.TrainingConfigStore
import com.wasterec.app.utils.resizeWithEdgePadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ImportDatasetViewModel(
    application : Application,
    val context: Context,
    val navHostController: NavHostController,
    val trainignDataset : SnapshotStateList<TrainingModel>,
    val selectedIndex : MutableState<Int>,
    val datasetManager : MutableState<DatasetManager>,
    val datasetClassList : SnapshotStateList<DatasetClass>,
    val selectedLabel : MutableState<DatasetClass>
) : AndroidViewModel(application = application) {

    var dirichletDistribution = DirichletDistribution(6, 200.0)
    var classCount : MutableList<Int> = mutableStateListOf(0,0,0,0,0,0)
    val isClassCountMeetRequirement : MutableState<Boolean> = mutableStateOf(false)
    val showCancelConfirmDialog = mutableStateOf(false)
    val isImportingFolder : MutableState<Boolean> = mutableStateOf(false)
    val selectedSeed : MutableState<Int?> = mutableStateOf(DatasetSeedStore.getEffectiveSeed(context))
    val selectedLearningRate : MutableState<Float> = mutableStateOf(TrainingConfigStore.getLearningRate(context))

    // Urutan label 0-5: Plastik, Kertas, Kaca, Logam, Kardus, Sampah/Lainnya/Trash (ID + EN fallback)
    private val labelFolderKeywords: List<List<String>> = listOf(
        listOf("plastik", "plastic"),
        listOf("kertas", "paper"),
        listOf("kaca", "glass"),
        listOf("logam", "metal"),
        listOf("kardus", "cardboard"),
        listOf("sampah", "lainnya", "trash", "other", "others", "garbage", "waste")
    )

    fun reInit() {
        datasetManager.value.loadData(trainignDataset.map { it.copy() }.toMutableList())
        datasetManager.value.lockTrainingDataFromPreprocessing = false
        val effectiveSeed = DatasetSeedStore.getEffectiveSeed(context)
        selectedSeed.value = effectiveSeed
        datasetManager.value.datasetSeed = effectiveSeed
        selectedLearningRate.value = TrainingConfigStore.getLearningRate(context)
    }

    fun selectSeed(seed: Int?) {
        DatasetSeedStore.saveSeed(context, seed)
        val effectiveSeed = DatasetSeedStore.getEffectiveSeed(context)
        selectedSeed.value = effectiveSeed
        datasetManager.value.datasetSeed = effectiveSeed
    }

    fun selectLearningRate(learningRate: Float) {
        TrainingConfigStore.saveLearningRate(context, learningRate)
        selectedLearningRate.value = learningRate
    }

    fun getTrainingDatasetCount():Int{
        return trainignDataset.size
    }

    fun getClassCount(){
        datasetManager.value.getEachLabelCount().forEachIndexed { idx, value ->
            classCount[idx] = value
        }
    }

    fun validateClassCount(){
        var isMeetMinMaxCount = true
        datasetManager.value.getEachLabelCount().forEachIndexed { idx, value ->
            println("Label ${datasetClassList[idx].className} : $value , minium : ${datasetClassList[idx].minimunCount}")
            if(value < datasetClassList[idx].minimunCount ){
                isMeetMinMaxCount = false
            }else if(value > datasetClassList[idx].maximumCount){
                isMeetMinMaxCount = false
            }
        }
        isClassCountMeetRequirement.value = isMeetMinMaxCount
    }

    fun resetState(){
        isClassCountMeetRequirement.value = false
    }

    fun confirmTrainingCancellation(){
        navigateToHome()
        showCancelConfirmDialog.value = false
    }

    fun cancelTrainingCancellation(){
        showCancelConfirmDialog.value = false
    }

    fun navigateToHome() {
        navHostController.navigate(Destination.Home) {
            // Pop semua rute di atas Home, tapi Home-nya sendiri tidak ikut dihapus (inclusive = false)
            popUpTo(Destination.Home) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    private fun matchLabelIndex(folderName: String): Int? {
        val normalized = folderName.lowercase(Locale.ROOT).trim()
        labelFolderKeywords.forEachIndexed { index, keywords ->
            val matched = keywords.any { kw ->
                Regex("(^|[^a-z])${Regex.escape(kw)}([^a-z]|$)").containsMatchIn(normalized)
            }
            if (matched) return index
        }
        return null
    }

    private fun isImageDocument(mimeType: String?, displayName: String?): Boolean {
        if (mimeType != null && mimeType.startsWith("image/")) return true
        val lowerName = displayName?.lowercase(Locale.ROOT) ?: return false
        return lowerName.endsWith(".jpg") ||
            lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".png") ||
            lowerName.endsWith(".webp")
    }

    fun importDatasetFromFolder(treeUri: Uri) {
        if (isImportingFolder.value) return
        isImportingFolder.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val importedItems = mutableListOf<TrainingModel>()
            val matchedLabels = mutableSetOf<Int>()

            try {
                val resolver = context.contentResolver
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)

                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )

                val labelFolders = mutableListOf<Pair<Int, String>>()
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(idIdx)
                        val displayName = cursor.getString(nameIdx) ?: ""
                        val mimeType = cursor.getString(mimeIdx) ?: ""
                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            val labelIndex = matchLabelIndex(displayName)
                            if (labelIndex != null) {
                                labelFolders.add(labelIndex to docId)
                            }
                        }
                    }
                }

                for ((labelIndex, folderDocId) in labelFolders.sortedBy { it.first }) {
                    matchedLabels.add(labelIndex)
                    val folderChildrenUri =
                        DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)

                    val imageDocs = mutableListOf<Pair<String, String>>()
                    resolver.query(folderChildrenUri, projection, null, null, null)?.use { fileCursor ->
                        val idIdx = fileCursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameIdx = fileCursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeIdx = fileCursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

                        while (fileCursor.moveToNext()) {
                            val fileDocId = fileCursor.getString(idIdx)
                            val fileName = fileCursor.getString(nameIdx) ?: ""
                            val fileMime = fileCursor.getString(mimeIdx)

                            if (fileMime != DocumentsContract.Document.MIME_TYPE_DIR &&
                                isImageDocument(fileMime, fileName)
                            ) {
                                imageDocs.add(fileName.lowercase(Locale.ROOT) to fileDocId)
                            }
                        }
                    }

                    // Sort berdasarkan nama file agar urutan awal selalu deterministik
                    imageDocs.sortBy { it.first }

                    for ((_, fileDocId) in imageDocs) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileDocId)
                        val bitmap: Bitmap? = resolver.openInputStream(fileUri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                        if (bitmap != null) {
                            val preparedBitmap =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    resizeWithEdgePadding(bitmap)
                                } else {
                                    bitmap
                                }
                            importedItems.add(TrainingModel(preparedBitmap, labelIndex))
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    if (matchedLabels.isEmpty()) {
                        Toast.makeText(
                            context,
                            "Tidak ditemukan folder label (Plastik/Kertas/Kaca/Logam/Kardus/Sampah)",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        trainignDataset.removeAll { it.Label in matchedLabels }
                        trainignDataset.addAll(importedItems)
                        reInit()
                        getClassCount()
                        validateClassCount()
                        Toast.makeText(
                            context,
                            "Berhasil mengimpor ${importedItems.size} gambar dari ${matchedLabels.size} folder label",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Gagal membaca folder dataset: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isImportingFolder.value = false
                }
            }
        }
    }

}