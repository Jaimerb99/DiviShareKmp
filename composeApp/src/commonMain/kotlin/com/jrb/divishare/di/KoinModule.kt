package com.jrb.divishare.di

import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.BearerTokenCache
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.createApiClient
import com.jrb.divishare.data.remote.datasource.AuthRemoteDataSource
import com.jrb.divishare.data.repo.ExpenseRepositoryImpl
import com.jrb.divishare.data.repo.GroupRepositoryImpl
import com.jrb.divishare.data.repo.UserRepositoryImpl
import com.jrb.divishare.db.createDatabase
import com.jrb.divishare.db.getDatabaseBuilder
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.GetInitialDestinationUseCase
import com.jrb.divishare.domain.usecase.auth.*
import com.jrb.divishare.domain.usecase.groups.GetMyGroupsUseCase
import com.jrb.divishare.presentation.screens.auth.forgotpassword.ForgotPasswordViewModel
import com.jrb.divishare.presentation.screens.auth.login.LoginViewModel
import com.jrb.divishare.presentation.screens.auth.registration.RegistrationViewModel
import com.jrb.divishare.presentation.screens.expense.ExpenseViewModel
import com.jrb.divishare.presentation.screens.home.HomeViewModel
import com.jrb.divishare.presentation.screens.newproject.NewProjectViewModel
import com.jrb.divishare.presentation.screens.onboarding.OnboardingViewModel
import com.jrb.divishare.presentation.screens.project.ProjectViewModel
import com.jrb.divishare.presentation.screens.splash.SplashViewModel
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule: Module = module {

    // 1. DATA SOURCES, CLIENTS & DATABASE
    single { ApiConfig.default() }
    single { PreferencesLocalDataSource(get()) }
    single { SessionLocalDataSource(get()) }
    single<HttpClient> { createApiClient(get(), get()) }
    single { BearerTokenCache(get()) }
    single { AuthRemoteDataSource(get()) }

    single<AppDatabase> { createDatabase(getDatabaseBuilder()) }
    single { get<AppDatabase>().groupDao() }
    single { get<AppDatabase>().expenseDao() }

    // 2. REPOSITORIES
    single<GroupRepository> { GroupRepositoryImpl(get()) }
    single<ExpenseRepository> { ExpenseRepositoryImpl() }
    single<UserRepository> { UserRepositoryImpl(get(), get(), get()) }

    // 3. USE CASES (Domain Layer)
    factory { GetInitialDestinationUseCase(get()) }
    factory { CheckOnboardingStatusUseCase(get()) }
    factory { LoginUseCase(get(), get()) }
    factory { SignUpUseCase(get(), get()) }
    factory { SendRecoveryEmailUseCase(get()) }
    factory { GetUserIdUseCase(get()) }
    factory { GetMyGroupsUseCase(get()) }
    factory { ResetPasswordUseCase(get()) }
    factory { CompleteOnboardingUseCase(get()) }

    // 4. VIEWMODELS (Presentation Layer)
    viewModel { SplashViewModel(get()) }
    viewModel { LoginViewModel(get(), get()) }
    viewModel { RegistrationViewModel(get()) }
    viewModel { ForgotPasswordViewModel(get(), get()) }
    viewModel { OnboardingViewModel(get()) }
    viewModel { HomeViewModel(get(), get()) }
    viewModel { NewProjectViewModel(get(), get(), get()) }

    viewModel { ProjectViewModel(get(), get()) }
    viewModel { ExpenseViewModel() }
}
