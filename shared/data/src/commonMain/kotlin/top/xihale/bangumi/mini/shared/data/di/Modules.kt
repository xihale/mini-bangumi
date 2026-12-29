package top.xihale.bangumi.mini.shared.data.di

import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheIndexStore
import top.xihale.bangumi.mini.shared.data.cache.CacheInvalidationCoordinator
import top.xihale.bangumi.mini.shared.data.cache.DiskCacheStore
import top.xihale.bangumi.mini.shared.data.cache.MemoryLruCache
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCacheImpl
import top.xihale.bangumi.mini.shared.data.cache.OkioDiskCacheStore
import top.xihale.bangumi.mini.shared.data.cache.SqlDelightCacheIndexStore
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserCollectionStatusStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.libnative.cache.CacheStoragePaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import okio.FileSystem
import okio.Path.Companion.toPath
import top.xihale.bangumi.mini.shared.data.parser.SignParser
import top.xihale.bangumi.mini.shared.data.parser.bgm.MonoParser
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.parser.bgm.UserParser
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository
import top.xihale.bangumi.mini.shared.data.repository.ImageRepository
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.SignRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.data.repository.impl.BlogRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.CacheRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.ChoreRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.CollectionRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.DatabaseRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.GroupRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.ImageRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.IndexRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.MonoRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.SignRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.SubjectRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.TimelineRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.TopicRepositoryImpl
import top.xihale.bangumi.mini.shared.data.repository.impl.UserRepositoryImpl
import top.xihale.bangumi.mini.shared.data.usecase.CloudflareOptimizeUseCase
import top.xihale.bangumi.mini.shared.data.usecase.ImageRepoUseCase
import top.xihale.bangumi.mini.shared.data.usecase.MonoRepoUseCase
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

private val dataModule = module {
    singleOf(::PreferenceStore)
    singleOf(::ApiClient)
    singleOf(::ApiCookiesStorage) { bind<BaseCookiesStorage>() }
    singleOf(::UserManager)
    singleOf(::PersonalStateStore)
    single {
        UserCollectionStatusStore(
            subjectRepository = get(),
            personalStateStore = get(),
            userManager = get(),
        )
    }
    single { createPagingConfig(20) }
}

private val cacheModules = module {
    single { MemoryLruCache() }
    single<CacheIndexStore> { SqlDelightCacheIndexStore() }
    single<DiskCacheStore> {
        OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = CacheStoragePaths.multiCacheDir().toPath(),
            indexStore = get(),
        )
    }
    single<MultiLevelCache> {
        MultiLevelCacheImpl(
            memoryCache = get(),
            diskCache = get(),
            backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }
    single {
        CacheInvalidationCoordinator(
            multiLevelCache = get(),
            diskCacheStore = get(),
            personalStateStore = get(),
            databaseRepository = get(),
            onMyCollectionMutated = {
                (get<SubjectRepository>() as? SubjectRepositoryImpl)?.markMyCollectionSnapshotsStale()
            },
            onUserScopeCleared = {
                (get<SubjectRepository>() as? SubjectRepositoryImpl)?.clearUserCollectionSnapshotCache()
            },
        )
    }
}

private val repositoryModules = module {
    single<SignRepository> { SignRepositoryImpl(get(), get()) }
    single<DatabaseRepository> { DatabaseRepositoryImpl(get()) }
    single<ImageRepository> { ImageRepositoryImpl(get(), get(), get()) }
    single<CacheRepository> { CacheRepositoryImpl() }
    single<UserRepository> { UserRepositoryImpl(get(), get(), get(), get()) }
    single<SubjectRepository> { SubjectRepositoryImpl(get(), get(), get(), get(), get(), get()) }
    single<MonoRepository> { MonoRepositoryImpl(get(), get(), get(), get(), get()) }
    single<BlogRepository> { BlogRepositoryImpl(get(), get(), get()) }
    single<TimelineRepository> { TimelineRepositoryImpl(get(), get(), get()) }
    single<ChoreRepository> { ChoreRepositoryImpl(get(), get()) }
    single<GroupRepository> { GroupRepositoryImpl(get(), get(), get()) }
    single<TopicRepository> { TopicRepositoryImpl(get(), get()) }
    single<CollectionRepository> { CollectionRepositoryImpl(get(), get(), get()) }
    single<IndexRepository> { IndexRepositoryImpl(get(), get(), get(), get(), get(), get()) }
}


private val useCaseModules = module {
    singleOf(::CloudflareOptimizeUseCase)
    factoryOf(::MonoRepoUseCase)
    factoryOf(::ImageRepoUseCase)
}

private val converterModules = module {
    singleOf(::SignParser)
    singleOf(::UserParser)
    singleOf(::SubjectParser)
    singleOf(::MonoParser)
    single { defaultJson }
}

val dataModules = arrayOf(
    dataModule,
    cacheModules,
    repositoryModules,
    converterModules,
    useCaseModules,
)
