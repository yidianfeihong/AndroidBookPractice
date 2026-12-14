package com.example.composeTutorial.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class ProfileUiState(
    val isLoading: Boolean = false,
    val userName: String = "",
    val orderCount: Int = 0,
    val errorMsg: String? = null
)

class ProfileViewModel(
    private val userRepo: UserRepository,
    private val orderRepo: OrderRepository
) : ViewModel() {

    // 1. 内部可变，对外只暴露不可变 StateFlow（与 LiveData 封装习惯一致）
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadProfile(userId: String) {
        // viewModelScope 默认跑在 Dispatchers.Main.immediate（主线程）
        viewModelScope.launch {
            // 2. 用 update { it.copy(...) } 做原子更新，比直接 _uiState.value = ... 更安全
            _uiState.update { it.copy(isLoading = true, errorMsg = null) }
            _uiState.update {
                it.copy(isLoading = false)
            }

            try {
                // 3. coroutineScope + async 实现两个接口并行请求
                val (user, count) = coroutineScope {
                    val userDeferred = async(Dispatchers.IO) { userRepo.fetchUser(userId) }
                    val countDeferred = async(Dispatchers.IO) { orderRepo.fetchOrderCount(userId) }
                    userDeferred.await() to countDeferred.await()
                }

                _uiState.update {
                    it.copy(isLoading = false, userName = user.name, orderCount = count)
                }
            } catch (e: CancellationException) {
                // ⚠️ 高频深坑：协程取消靠抛出 CancellationException 实现，千万不能吞掉！
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMsg = e.message) }
            }
        }
    }
}