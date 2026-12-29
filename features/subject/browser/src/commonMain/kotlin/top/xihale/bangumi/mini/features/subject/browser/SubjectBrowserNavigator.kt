package top.xihale.bangumi.mini.features.subject.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_browser_detail_placeholder
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserViewModel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin

val subjectBrowserModule = module {
    viewModelOf(::SubjectBrowserViewModel)

    navScope {
        navigation<Screen.SubjectBrowser>(
            metadata = ListDetailSceneStrategy.listPane(
                detailPlaceholder = {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(ContentMargin),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.subject_browser_detail_placeholder),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            )
        ) { key ->
            SubjectBrowserRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
