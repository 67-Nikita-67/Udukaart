package ee.ut.udukaart

interface WalkDetection {
    fun setEnabled(enabled: Boolean)
    fun addListener(listener: (Boolean) -> Unit)
    fun removeListener(listener: (Boolean) -> Unit)
}

class DemoWalkDetection : WalkDetection {
    private val listeners = mutableSetOf<(Boolean) -> Unit>()
    private var enabled = false

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        listeners.forEach { it(enabled) }
    }

    override fun addListener(listener: (Boolean) -> Unit) {
        listeners.add(listener)
        listener(enabled)
    }

    override fun removeListener(listener: (Boolean) -> Unit) {
        listeners.remove(listener)
    }
}