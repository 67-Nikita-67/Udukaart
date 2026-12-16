package ee.ut.udukaart

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object C14WalkingState {

    private val mutableWalking =
        MutableStateFlow(false)

    val walking =
        mutableWalking.asStateFlow()

    fun started() {

        mutableWalking.value = true
    }

    fun stopped() {

        mutableWalking.value = false
    }
}