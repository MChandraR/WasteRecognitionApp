package com.wasterec.app.feature.importdataset.view

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wasterec.app.feature.importdataset.components.LabelListCard
//import com.wasterec.app.feature.importdataset.data.datasetClassList
import com.wasterec.app.feature.importdataset.viewmodel.ImportDatasetViewModel
import com.wasterec.app.feature.training.ui.trainingColorList
import com.wasterec.app.model.Destination
import com.wasterec.app.shared.components.AlertWithConfirmation
import com.wasterec.app.shared.components.MyButton
import com.wasterec.app.ui.color.ColorAsset
import com.wasterec.app.ui.theme.Typography
import com.wasterec.app.utils.DatasetSeedConfig
import com.wasterec.app.utils.TrainingConfigStore
import kotlinx.coroutines.Dispatchers

@Composable
fun ImportDatasetView(
    importDatasetViewModel: ImportDatasetViewModel? = null,
){
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            importDatasetViewModel?.importDatasetFromFolder(uri)
        }
    }

    BackHandler() {
        importDatasetViewModel?.showCancelConfirmDialog?.value = true
    }

    LaunchedEffect(Dispatchers.IO) {
        importDatasetViewModel?.reInit()
        importDatasetViewModel?.getClassCount()
        importDatasetViewModel?.validateClassCount()
    }

    Box (modifier = Modifier.background(Color.White).fillMaxSize()){
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Text(
                buildAnnotatedString {
                    append("Pilih")
                    withStyle(
                        style = SpanStyle(
                            fontSize = Typography.titleMedium.fontSize,
                            color = ColorAsset.primaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(" 100 ")
                    }
                    append("gambar sebagai dataset pelatihan")
                },
                fontSize = Typography.titleLarge.fontSize,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
            )
            Text(
                buildAnnotatedString {
                    append("Jumlah gambar dipilih ")
                    withStyle(
                        style = SpanStyle(
                            fontSize = Typography.titleLarge.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = ColorAsset.primaryYellow
                        )
                    ) {
                        append("${importDatasetViewModel?.getTrainingDatasetCount() ?: 0}")
                    }
                    withStyle(
                        style = SpanStyle(
                            fontSize = Typography.titleMedium.fontSize,
                            fontWeight = FontWeight.Bold,
                            color = ColorAsset.primaryBlue
                        )
                    ) {
                        append("/100")
                    }
                },
                fontSize = Typography.titleMedium.fontSize,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(.5f))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(10.dp)
            ) {
                (importDatasetViewModel?.datasetClassList
                    ?: importDatasetViewModel?.datasetClassList)?.forEachIndexed { idx, value ->
                    LabelListCard(
                        value.className,
                        "(${(importDatasetViewModel?.classCount?.get(idx)) ?: 0} gambar)",
                        leadingIcon = value.icon,
                        modifier = Modifier.height(75.dp).clickable {
                            importDatasetViewModel?.resetState()
                            importDatasetViewModel?.selectedLabel?.value = value
                            importDatasetViewModel?.selectedIndex?.value =
                                importDatasetViewModel.datasetClassList.indexOf(value)
                            importDatasetViewModel?.navHostController?.navigate(Destination.Import)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (DatasetSeedConfig.SHOW_SEED_SELECTOR) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Seed Dataset",
                        fontSize = Typography.bodyMedium.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = ColorAsset.primaryBlue
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val currentSeed = importDatasetViewModel?.selectedSeed?.value
                        DatasetSeedConfig.AVAILABLE_SEEDS.forEach { seedOption ->
                            val isSelected = currentSeed == seedOption
                            FilterChip(
                                selected = isSelected,
                                onClick = { importDatasetViewModel?.selectSeed(seedOption) },
                                label = {
                                    Text(text = seedOption?.toString() ?: "Random")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ColorAsset.primaryBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Learning Rate",
                    fontSize = Typography.bodyMedium.fontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = ColorAsset.primaryBlue
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val currentLr = importDatasetViewModel?.selectedLearningRate?.value
                        ?: TrainingConfigStore.DEFAULT_LEARNING_RATE
                    TrainingConfigStore.AVAILABLE_LEARNING_RATES.forEach { lrOption ->
                        val isSelected = currentLr == lrOption
                        FilterChip(
                            selected = isSelected,
                            onClick = { importDatasetViewModel?.selectLearningRate(lrOption) },
                            label = {
                                Text(text = lrOption.toString())
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ColorAsset.primaryBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            OutlinedButton(
                modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ColorAsset.primaryBlue),
                enabled = !(importDatasetViewModel?.isImportingFolder?.value ?: false),
                onClick = {
                    folderPickerLauncher.launch(null)
                }
            ) {
                if (importDatasetViewModel?.isImportingFolder?.value == true) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ColorAsset.primaryBlue
                    )
                    Text(
                        " Mengimpor Folder...",
                        fontSize = Typography.titleMedium.fontSize,
                        color = ColorAsset.primaryBlue,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    )
                } else {
                    Text(
                        "Open Dataset Folder",
                        fontSize = Typography.titleMedium.fontSize,
                        color = ColorAsset.primaryBlue,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            MyButton(
                modifier = Modifier.padding(10.dp).fillMaxWidth(),
                enabled = ((importDatasetViewModel?.trainignDataset?.size
                    ?: 0) >= 100 && (importDatasetViewModel?.isClassCountMeetRequirement?.value
                    ?: true)) || false,
                onClick = {
                    importDatasetViewModel?.navHostController?.navigate(Destination.Annotate)
                }
            ) {
                Text(
                    "Selanjutnya",
                    fontSize = Typography.titleMedium.fontSize,
                    modifier = Modifier.padding(10.dp)
                )
            }

        }

        //Alert untuk konfirm ke user apakah ingin membatalkan training ?
        AlertWithConfirmation(
            title = "Batalkan Training",
            message = "Apakah anda yakin ingin membatalkan training?",
            showAlert = importDatasetViewModel?.showCancelConfirmDialog?.value  ?:  false,
            onCancel = {
                importDatasetViewModel?.cancelTrainingCancellation()
            },
            onConfirm = {
                importDatasetViewModel?.confirmTrainingCancellation()
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ImportDatasetViewPreview(){
    ImportDatasetView(null)
}