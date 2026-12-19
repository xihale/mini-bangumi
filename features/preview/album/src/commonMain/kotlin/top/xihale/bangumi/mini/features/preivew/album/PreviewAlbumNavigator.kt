package top.xihale.bangumi.mini.features.preivew.album

import top.xihale.bangumi.mini.features.preivew.album.business.PreviewAlbumViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val previewAlbumModule = module {
    viewModel { (param: ListAlbumParam) ->
        PreviewAlbumViewModel(param = param, imageRepository = get())
    }
}
