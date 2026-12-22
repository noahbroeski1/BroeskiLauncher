package com.broeski.launcher.di

import android.content.Context
import androidx.room.Room
import com.broeski.launcher.data.local.AppPolicyDao
import com.broeski.launcher.data.local.DrawerDao
import com.broeski.launcher.data.local.HomeFolderDao
import com.broeski.launcher.data.local.HomeGridDao
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.local.NotificationStatsDao
import com.broeski.launcher.data.local.PinnedShortcutDao
import com.broeski.launcher.data.local.WidgetStackDao
import com.broeski.launcher.data.repository.AndroidAppRepository
import com.broeski.launcher.data.repository.AppPolicyRepository
import com.broeski.launcher.data.repository.AppRepository
import com.broeski.launcher.data.repository.DataStoreOnboardingRepository
import com.broeski.launcher.data.repository.DataStoreThemeRepository
import com.broeski.launcher.data.repository.DrawerRepository
import com.broeski.launcher.data.repository.HomeGridRepository
import com.broeski.launcher.data.repository.NotificationStatsRepository
import com.broeski.launcher.data.repository.OnboardingRepository
import com.broeski.launcher.data.repository.PinnedShortcutRepository
import com.broeski.launcher.data.repository.RoomAppPolicyRepository
import com.broeski.launcher.data.repository.RoomDrawerRepository
import com.broeski.launcher.data.repository.RoomHomeGridRepository
import com.broeski.launcher.data.repository.RoomNotificationStatsRepository
import com.broeski.launcher.data.repository.RoomPinnedShortcutRepository
import com.broeski.launcher.data.repository.RoomWidgetStackRepository
import com.broeski.launcher.data.repository.ThemeRepository
import com.broeski.launcher.data.repository.WidgetStackRepository
import com.broeski.launcher.ui.challenge.DelayBreatheChallengePlugin
import com.broeski.launcher.ui.challenge.LaunchChallengePlugin
import com.broeski.launcher.ui.challenge.MathQuizChallengePlugin
import com.broeski.launcher.ui.challenge.PatternMemoryChallengePlugin
import com.broeski.launcher.ui.challenge.TypingIntentionChallengePlugin
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindModule {
    @Binds
    @Singleton
    abstract fun bindAppRepository(impl: AndroidAppRepository): AppRepository

    @Binds
    @Singleton
    abstract fun bindThemeRepository(impl: DataStoreThemeRepository): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindOnboardingRepository(
        impl: DataStoreOnboardingRepository,
    ): OnboardingRepository

    @Binds
    @Singleton
    abstract fun bindAppPolicyRepository(impl: RoomAppPolicyRepository): AppPolicyRepository

    @Binds
    @Singleton
    abstract fun bindPinnedShortcutRepository(
        impl: RoomPinnedShortcutRepository,
    ): PinnedShortcutRepository

    @Binds
    @Singleton
    abstract fun bindNotificationStatsRepository(
        impl: RoomNotificationStatsRepository,
    ): NotificationStatsRepository

    @Binds
    @Singleton
    abstract fun bindWidgetStackRepository(
        impl: RoomWidgetStackRepository,
    ): WidgetStackRepository

    @Binds
    @Singleton
    abstract fun bindHomeGridRepository(
        impl: RoomHomeGridRepository,
    ): HomeGridRepository

    @Binds
    @Singleton
    abstract fun bindDrawerRepository(
        impl: RoomDrawerRepository,
    ): DrawerRepository

    @Binds
    @IntoSet
    abstract fun bindDelayBreatheChallengePlugin(
        impl: DelayBreatheChallengePlugin,
    ): LaunchChallengePlugin

    @Binds
    @IntoSet
    abstract fun bindMathQuizChallengePlugin(
        impl: MathQuizChallengePlugin,
    ): LaunchChallengePlugin

    @Binds
    @IntoSet
    abstract fun bindTypingIntentionChallengePlugin(
        impl: TypingIntentionChallengePlugin,
    ): LaunchChallengePlugin

    @Binds
    @IntoSet
    abstract fun bindPatternMemoryChallengePlugin(
        impl: PatternMemoryChallengePlugin,
    ): LaunchChallengePlugin
}

@Module
@InstallIn(SingletonComponent::class)
object AppProvideModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun provideLauncherDatabase(
        @ApplicationContext context: Context,
    ): LauncherDatabase = Room.databaseBuilder(
        context,
        LauncherDatabase::class.java,
        LauncherDatabase.DATABASE_NAME,
    )
        .addMigrations(
            LauncherDatabase.MIGRATION_1_2,
            LauncherDatabase.MIGRATION_2_3,
            LauncherDatabase.MIGRATION_3_4,
            LauncherDatabase.MIGRATION_4_5,
            LauncherDatabase.MIGRATION_5_6,
            LauncherDatabase.MIGRATION_6_7,
            LauncherDatabase.MIGRATION_7_8,
            LauncherDatabase.MIGRATION_8_9,
        )
        .build()

    @Provides
    @Singleton
    fun provideAppPolicyDao(database: LauncherDatabase): AppPolicyDao = database.appPolicyDao()

    @Provides
    @Singleton
    fun providePinnedShortcutDao(database: LauncherDatabase): PinnedShortcutDao =
        database.pinnedShortcutDao()

    @Provides
    @Singleton
    fun provideNotificationStatsDao(database: LauncherDatabase): NotificationStatsDao =
        database.notificationStatsDao()

    @Provides
    @Singleton
    fun provideWidgetStackDao(database: LauncherDatabase): WidgetStackDao =
        database.widgetStackDao()

    @Provides
    @Singleton
    fun provideHomeGridDao(database: LauncherDatabase): HomeGridDao =
        database.homeGridDao()

    @Provides
    @Singleton
    fun provideHomeFolderDao(database: LauncherDatabase): HomeFolderDao =
        database.homeFolderDao()

    @Provides
    @Singleton
    fun provideDrawerDao(database: LauncherDatabase): DrawerDao =
        database.drawerDao()
}
