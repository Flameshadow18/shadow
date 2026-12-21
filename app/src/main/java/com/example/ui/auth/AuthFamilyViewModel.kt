package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilyType
import com.example.data.remote.ServiceProfile
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.FamilyAndCommunityRepository
import com.example.data.repository.StudyProgramRepository
import com.example.i18n.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthFamilyUiState(
    val uid: String = "",
    val userProfile: UserProfileDoc? = null,
    val familyHousehold: FamilyHouseholdDoc? = null,
    val isAdmin: Boolean = false,
    val isLoadingProfile: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFamilyViewModel(
    private val uid: String,
    private val familyRepository: FamilyAndCommunityRepository,
    private val studyRepository: StudyProgramRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    private val _isSaving = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)
    private val _isLoadingProfile = MutableStateFlow(true)

    private val profileFlow = familyRepository.observeUserProfile(uid)
        .catch { e ->
            _isLoadingProfile.value = false
            _errorMessage.value = e.localizedMessage ?: txt(
                "Erreur lors du chargement du profil.",
                "Error loading profile.",
                "Error al cargar el perfil."
            )
            emit(null)
        }

    private val householdFlow = profileFlow.flatMapLatest { profile ->
        _isLoadingProfile.value = false
        val familyId = profile?.familyId.orEmpty()
        if (familyId.isNotBlank()) {
            familyRepository.observeFamilyHousehold(familyId, uid)
                .catch { emit(null) }
        } else {
            flowOf(null)
        }
    }

    val uiState: StateFlow<AuthFamilyUiState> = combine(
        profileFlow,
        householdFlow,
        _isAdmin,
        _isLoadingProfile,
        combine(_isSaving, _errorMessage, _successMessage) { saving, err, ok ->
            Triple(saving, err, ok)
        }
    ) { profile, household, admin, loading, meta ->
        AuthFamilyUiState(
            uid = uid,
            userProfile = profile,
            familyHousehold = household,
            isAdmin = admin,
            isLoadingProfile = loading,
            isSaving = meta.first,
            errorMessage = meta.second,
            successMessage = meta.third
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AuthFamilyUiState(uid = uid, isLoadingProfile = true)
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _isAdmin.value = familyRepository.checkIsAdmin()
        }
    }

    fun saveOnboarding(
        displayName: String,
        email: String,
        familyType: FamilyType,
        childrenAges: List<Int>,
        serviceProfile: ServiceProfile,
        joinFamilyCode: String?,
        familyName: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            val cleanAges = if (familyType.supportsChildren) childrenAges else emptyList()
            val result = familyRepository.saveOnboardingAndFamily(
                displayName = displayName,
                email = email,
                familyType = familyType.code,
                childrenAges = cleanAges,
                serviceProfile = serviceProfile.code,
                joinFamilyCode = joinFamilyCode,
                familyName = familyName
            )
            result.onSuccess { savedProfile ->
                // Adapte le programme Culte familial selon la composition du foyer
                val modified = studyRepository.adaptFamilySessionsForComposition(
                    familyTypeCode = savedProfile.familyType,
                    childrenAges = savedProfile.childrenAges
                )
                if (joinFamilyCode.isNullOrBlank() && savedProfile.familyId.isNotBlank()) {
                    // Synchronise les thèmes de départ adaptés pour le foyer nouvellement créé
                    modified.take(12).forEach { session ->
                        familyRepository.syncFamilySession(
                            familyId = savedProfile.familyId,
                            memberUids = listOf(uid),
                            session = session
                        )
                    }
                }
                _successMessage.value = txt(
                    "Profil et programme familial enregistrés !",
                    "Profile and family program saved!",
                    "¡Perfil y programa familiar guardados!"
                )
            }.onFailure { err ->
                _errorMessage.value = when {
                    joinFamilyCode?.isNotBlank() == true ->
                        txt(
                            "Code foyer introuvable ou accès refusé. Vérifiez le code FAM_... auprès de votre conjoint(e).",
                            "Household code not found or access denied. Verify the FAM_... code with your spouse.",
                            "Código de hogar no encontrado o acceso denegado. Verifica el código FAM_... con tu cónyuge."
                        )
                    else -> err.localizedMessage ?: txt(
                        "Impossible d'enregistrer votre foyer.",
                        "Unable to save your household.",
                        "No se pudo guardar tu hogar."
                    )
                }
            }
            _isSaving.value = false
        }
    }

    fun updateServiceProfile(serviceProfile: ServiceProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            val result = familyRepository.updateServiceProfile(serviceProfile.code)
            result.onSuccess {
                val goalSummary = when {
                    serviceProfile.hasAnnualGoal ->
                        txt(
                            "${serviceProfile.monthlyGoalHours}h/mois · ${serviceProfile.annualGoalHours}h/an",
                            "${serviceProfile.monthlyGoalHours}h/mo · ${serviceProfile.annualGoalHours}h/yr",
                            "${serviceProfile.monthlyGoalHours}h/mes · ${serviceProfile.annualGoalHours}h/año"
                        )
                    serviceProfile.monthlyGoalHours > 0 ->
                        txt(
                            "${serviceProfile.monthlyGoalHours}h/mois",
                            "${serviceProfile.monthlyGoalHours}h/mo",
                            "${serviceProfile.monthlyGoalHours}h/mes"
                        )
                    else -> txt("Suivi libre", "Flexible tracking", "Seguimiento libre")
                }
                _successMessage.value = txt(
                    "Profil de prédication enregistré : ${serviceProfile.localizedLabel()} ($goalSummary)",
                    "Ministry profile saved: ${serviceProfile.localizedLabel()} ($goalSummary)",
                    "Perfil de predicación guardado: ${serviceProfile.localizedLabel()} ($goalSummary)"
                )
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: txt(
                    "Échec de la mise à jour du profil de prédication.",
                    "Failed to update ministry profile.",
                    "Error al actualizar el perfil de predicación."
                )
            }
            _isSaving.value = false
        }
    }

    fun updateFamilyComposition(
        familyName: String,
        familyType: FamilyType,
        childrenAges: List<Int>,
        serviceProfile: ServiceProfile? = null
    ) {
        val state = uiState.value
        val profile = state.userProfile ?: return
        val cleanAges = if (familyType.supportsChildren) childrenAges else emptyList()
        val isOwner = profile.familyRole == "owner" || state.familyHousehold?.ownerId == uid

        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            val result = familyRepository.updateFamilyComposition(
                familyId = profile.familyId,
                isOwner = isOwner,
                familyName = familyName,
                familyType = familyType.code,
                childrenAges = cleanAges
            )
            if (result.isSuccess && serviceProfile != null && serviceProfile.code != profile.serviceProfile) {
                familyRepository.updateServiceProfile(serviceProfile.code)
            }
            result.onSuccess {
                val modified = studyRepository.adaptFamilySessionsForComposition(
                    familyTypeCode = familyType.code,
                    childrenAges = cleanAges
                )
                val memberUids = state.familyHousehold?.members?.ifEmpty { listOf(uid) } ?: listOf(uid)
                if (profile.familyId.isNotBlank()) {
                    modified.take(12).forEach { session ->
                        familyRepository.syncFamilySession(
                            familyId = profile.familyId,
                            memberUids = memberUids,
                            session = session
                        )
                    }
                }
                _successMessage.value = txt(
                    "Paramètres enregistrés et programme adapté !",
                    "Settings saved and program tailored!",
                    "¡Ajustes guardados y programa adaptado!"
                )
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: txt(
                    "Échec de la mise à jour.",
                    "Update failed.",
                    "Error al actualizar."
                )
            }
            _isSaving.value = false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}

class AuthFamilyViewModelFactory(
    private val uid: String,
    private val familyRepository: FamilyAndCommunityRepository,
    private val studyRepository: StudyProgramRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthFamilyViewModel::class.java)) {
            return AuthFamilyViewModel(uid, familyRepository, studyRepository) as T
        }
        throw IllegalArgumentException("Unknown AuthFamilyViewModel: ${modelClass.name}")
    }
}
