package com.jrb.divishare.di

import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.db.createDatabase
import com.jrb.divishare.data.datasource.local.db.getDatabaseBuilder
import com.jrb.divishare.data.datasource.local.preferences.DataStoreLargeValues
import com.jrb.divishare.data.datasource.local.preferences.LargeValues
import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.secure.PreferencesSecretStore
import com.jrb.divishare.data.datasource.local.secure.SecretStore
import com.jrb.divishare.data.remote.BearerTokenCache
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.createApiClient
import com.jrb.divishare.data.remote.datasource.ActivityRemoteDataSource
import com.jrb.divishare.data.remote.datasource.AuthRemoteDataSource
import com.jrb.divishare.data.remote.datasource.CurrencyRemoteDataSource
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.NoticeRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.repo.ActivityRepositoryImpl
import com.jrb.divishare.data.repo.ContactsRepositoryImpl
import com.jrb.divishare.data.repo.CurrencyRepositoryImpl
import com.jrb.divishare.data.repo.ExpenseRepositoryImpl
import com.jrb.divishare.data.repo.GroupRepositoryImpl
import com.jrb.divishare.data.repo.LocalDataUploader
import com.jrb.divishare.data.repo.LocalLedger
import com.jrb.divishare.data.repo.NoticeRepositoryImpl
import com.jrb.divishare.data.repo.SettingsRepositoryImpl
import com.jrb.divishare.data.repo.SettlementRepositoryImpl
import com.jrb.divishare.data.repo.UserRepositoryImpl
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.LiveUpdateClient
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.data.sync.PaymentAnswers
import com.jrb.divishare.data.sync.SyncEngine
import com.jrb.divishare.data.sync.SyncRepositoryImpl
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.repo.ActivityRepository
import com.jrb.divishare.domain.repo.ContactsRepository
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.repo.SettlementRepository
import com.jrb.divishare.domain.repo.SyncRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.GetInitialDestinationUseCase
import com.jrb.divishare.domain.usecase.auth.*
import com.jrb.divishare.domain.usecase.auth.GoogleSignInUseCase
import com.jrb.divishare.domain.usecase.groups.CreateGroupUseCase
import com.jrb.divishare.domain.usecase.groups.ObserveGroupDetailUseCase
import com.jrb.divishare.platform.createPushGateway
import com.jrb.divishare.presentation.navigation.SessionViewModel
import com.jrb.divishare.presentation.screens.activity.ActivityViewModel
import com.jrb.divishare.presentation.screens.auth.forgotpassword.ForgotPasswordViewModel
import com.jrb.divishare.presentation.screens.auth.login.LoginViewModel
import com.jrb.divishare.presentation.screens.auth.registration.RegistrationViewModel
import com.jrb.divishare.presentation.screens.calculator.CalculatorViewModel
import com.jrb.divishare.presentation.screens.expense.ExpenseViewModel
import com.jrb.divishare.presentation.screens.home.HomeViewModel
import com.jrb.divishare.presentation.screens.importgroup.ImportGroupViewModel
import com.jrb.divishare.presentation.screens.joingroup.JoinGroupViewModel
import com.jrb.divishare.presentation.screens.newproject.NewProjectViewModel
import com.jrb.divishare.presentation.screens.onboarding.OnboardingViewModel
import com.jrb.divishare.presentation.screens.profile.ProfileViewModel
import com.jrb.divishare.presentation.screens.project.ProjectViewModel
import com.jrb.divishare.presentation.screens.settings.SettingsViewModel
import com.jrb.divishare.presentation.screens.splash.SplashViewModel
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule: Module = module {

    // 1. DATA SOURCES, CLIENTS & DATABASE
    single { ApiConfig.default() }
    single { PreferencesLocalDataSource(get()) }
    single { SessionLocalDataSource(get(), getOrNull<LargeValues>() ?: DataStoreLargeValues(get()), getOrNull<SecretStore>() ?: PreferencesSecretStore(get())) }
    single<HttpClient> { createApiClient(get(), get()) }
    single { BearerTokenCache(get()) }
    single { AuthRemoteDataSource(get()) }
    single { GroupRemoteDataSource(get()) }
    single { ExpenseRemoteDataSource(get()) }
    single { SettlementRemoteDataSource(get()) }
    single { ActivityRemoteDataSource(get()) }
    single { CurrencyRemoteDataSource(get()) }
    single { NoticeRemoteDataSource(get()) }

    single<AppDatabase> { createDatabase(getDatabaseBuilder()) }
    single { get<AppDatabase>().groupDao() }
    single { get<AppDatabase>().expenseDao() }
    single { get<AppDatabase>().settlementDao() }
    single { get<AppDatabase>().pendingOperationDao() }

    // 2. REPOSITORIES
    single { Outbox(get(), get(), get(), get(), get()) }
    single { CacheRefresher(get(), get(), get(), get(), get(), get(), get()) }
    single { SyncEngine(get(), get(), get(), get(), get(), get(), get(), get()) }
    single<SyncTrigger> { get<SyncEngine>() }
    single<SyncRepository> { SyncRepositoryImpl(get(), get()) }
    single { LiveUpdateClient(get(), get(), get(), get(), get(), get(), get()) }
    single { LocalLedger(get(), get(), get(), get(), get(), get()) }
    single { LocalDataUploader(get(), get(), get(), get(), get(), get(), get()) }
    single<GroupRepository> { GroupRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), get()) }
    single<ExpenseRepository> { ExpenseRepositoryImpl(get(), get(), get(), get(), get()) }
    single<SettlementRepository> { SettlementRepositoryImpl(get(), get()) }
    single { PaymentAnswers(get(), get()) }
    single<ActivityRepository> { ActivityRepositoryImpl(get(), get()) }
    single<UserRepository> { UserRepositoryImpl(get(), get(), get(), get(), get(), get()) }
    single<CurrencyRepository> { CurrencyRepositoryImpl(get(), get()) }
    single<NoticeRepository> { NoticeRepositoryImpl(get(), get(), get(), createPushGateway(), getOrNull(), getOrNull()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<ContactsRepository> { ContactsRepositoryImpl(get(), get(), get(), get()) }

    // 3. USE CASES (Domain Layer)
    factory { GetInitialDestinationUseCase(get()) }
    factory { CheckOnboardingStatusUseCase(get()) }
    factory { LoginUseCase(get(), get()) }
    factory { GoogleSignInUseCase(get(), get()) }
    factory { SignUpUseCase(get()) }
    factory { ConfirmRegistrationUseCase(get(), get()) }
    factory { CreateLocalAccountUseCase(get()) }
    factory { SendRecoveryEmailUseCase(get()) }
    factory { GetUserIdUseCase(get()) }
    factory { ResetPasswordUseCase(get()) }
    factory { VerifyRecoveryPinUseCase(get()) }
    factory { CompleteOnboardingUseCase(get()) }
    factory { LogoutUseCase(get()) }
    factory { CreateGroupUseCase(get()) }
    factory { ObserveGroupDetailUseCase(get(), get(), get()) }

    // 4. VIEWMODELS (Presentation Layer). Rewritten screen by screen.
    viewModel { SessionViewModel(get()) }
    viewModel { SplashViewModel(get()) }
    viewModel { LoginViewModel(get(), get(), get(), get()) }
    viewModel { RegistrationViewModel(get(), get(), get()) }
    viewModel { ForgotPasswordViewModel(get(), get(), get()) }
    viewModel { OnboardingViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { NewProjectViewModel(get(), get(), get(), get()) }
    viewModel { JoinGroupViewModel(get(), get()) }
    viewModel { ImportGroupViewModel(get(), get()) }
    viewModel { ProjectViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ActivityViewModel(get(), get(), get()) }
    viewModel { ProfileViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ExpenseViewModel(get(), get(), get()) }
    viewModel { CalculatorViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}