package top.xihale.bangumi.mini.shared.data.usecase

import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.awaitAll
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoWebInfo
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository

/**
 * [MonoRepoUseCase]
 *
 * @since 2025/5/18
 */
class MonoRepoUseCase(private val monoRepository: MonoRepository) {

    suspend fun fetchMonoDetail(monoId: Long, @MonoType type: Int) = awaitAll(
        block1 = { monoRepository.fetchMonoDetail(monoId, type) },
        block2 = { monoRepository.fetchMonoDetailByWeb(monoId, type).recover { ComposeMonoWebInfo.Empty } }
    ).map { it.data1.copy(webInfo = it.data2) }
}