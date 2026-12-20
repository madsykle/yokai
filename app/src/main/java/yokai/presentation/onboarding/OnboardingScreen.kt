package yokai.presentation.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import eu.kanade.tachiyomi.R
import yokai.i18n.MR
import yokai.presentation.onboarding.steps.PermissionStep
import yokai.presentation.onboarding.steps.StorageStep

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit = {},
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    val steps = remember { listOf(StorageStep(), PermissionStep()) }
    val step = currentStep.coerceIn(steps.indices)
    val isLastStep = step == steps.lastIndex

    BackHandler(enabled = step > 0, onBack = { currentStep = step - 1 })

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = steps[step].isComplete,
                    onClick = {
                        if (isLastStep) onComplete() else currentStep = step + 1
                    },
                ) {
                    Text(stringResource(if (isLastStep) R.string.onboarding_done else R.string.onboarding_continue))
                }
                if (step > 0) {
                    TextButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        onClick = { currentStep = step - 1 },
                    ) {
                        Text(stringResource(MR.strings.back))
                    }
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_step, step + 1, steps.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (isLastStep) R.string.onboarding_permissions_title else R.string.onboarding_storage_title,
                ),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(
                    if (isLastStep) R.string.onboarding_permissions_summary else R.string.onboarding_storage_summary,
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            steps[step].Content()
        }
    }
}
