package io.github.gamug.evangeliza.spike

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

/** The query lines and the SHA-256 of the queries file. */
class QueryInputs(val queries: List<String>, val sha256: String)

/** Preconditions and environment keys of the RSK-001 benchmark. */
object BenchmarkSetup {
    const val MODEL_FILE = "intfloat-multilingual-e5-small_quantized.onnx"
    const val QUERIES_FILE = "parity-queries.txt"
    private const val MODEL_BYTES = 118_322_512L
    private const val SECTION =
        "docs/ENVIRONMENT.md, section \"Search latency benchmark (RSK-001)\""
    private const val BYTES_PER_MB = 1024L * 1024L

    /** Fails with a message that names the ENVIRONMENT.md section; returns the queries. */
    fun check(modelDir: File): QueryInputs {
        check(Looper.myLooper() != Looper.getMainLooper()) {
            "The benchmark must not run on the main thread"
        }
        val model = File(modelDir, MODEL_FILE)
        check(model.isFile && model.canRead()) { "MISSING: model at ${model.path}; see $SECTION" }
        check(model.length() == MODEL_BYTES) {
            "Model size ${model.length()} is not $MODEL_BYTES; see $SECTION"
        }
        listOf("tokenizer.json", "tokenizer_config.json", "config.json", QUERIES_FILE).forEach {
            check(File(modelDir, it).isFile) { "MISSING: $it in ${modelDir.path}; see $SECTION" }
        }
        return readQueries(File(modelDir, QUERIES_FILE))
    }

    private fun readQueries(file: File): QueryInputs {
        val bytes = file.readBytes()
        val text =
            Charsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        val lines = text.removeSuffix("\n").split('\n')
        check(lines.none { it.isEmpty() }) { "$QUERIES_FILE has an empty line; see $SECTION" }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it)
        }
        return QueryInputs(lines, sha)
    }

    /** Puts the device and environment keys into [report]. */
    fun describe(
        context: Context,
        args: BenchmarkArguments,
        queriesSha256: String,
        report: BenchmarkReport
    ) {
        report.put("device.manufacturer", Build.MANUFACTURER)
        report.put("device.model", Build.MODEL)
        report.put("device.androidRelease", Build.VERSION.RELEASE)
        report.put("device.sdkInt", Build.VERSION.SDK_INT)
        report.put("device.abi", Build.SUPPORTED_ABIS[0])
        report.put("device.pageSize", Os.sysconf(OsConstants._SC_PAGESIZE))
        report.put("device.cpus", Runtime.getRuntime().availableProcessors())
        report.put(
            "app.debuggable",
            context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        )
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        report.put("device.memoryClassMb", manager.memoryClass)
        report.put("device.largeMemoryClassMb", manager.largeMemoryClass)
        report.put("device.maxHeapMb", Runtime.getRuntime().maxMemory() / BYTES_PER_MB)
        memory(manager, "start", report)
        report.put("thermalStatusStart", thermal(context))
        report.put("queriesSha256", queriesSha256)
        report.put("ortThreads", args.ortThreads)
        report.put("runLabel", args.runLabel)
    }

    /** Puts the memory figures at the end of the run into [report]. */
    fun describeEnd(context: Context, report: BenchmarkReport) {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        memory(manager, "end", report)
        report.put("thermalStatusEnd", thermal(context))
        report.put("vmHwmMb", ProcStatus.kb("VmHWM") / KB_PER_MB)
        report.put("vmRssMb", ProcStatus.kb("VmRSS") / KB_PER_MB)
        report.put("vmSwapMb", ProcStatus.kb("VmSwap") / KB_PER_MB)
        report.put("pssMb", android.os.Debug.getPss() / KB_PER_MB)
    }

    private fun memory(manager: ActivityManager, label: String, report: BenchmarkReport) {
        val info = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        report.put("mem.$label.availMb", info.availMem / BYTES_PER_MB)
        report.put("mem.$label.totalMb", info.totalMem / BYTES_PER_MB)
        report.put("mem.$label.thresholdMb", info.threshold / BYTES_PER_MB)
        report.put("mem.$label.lowMemory", info.lowMemory)
    }

    private fun thermal(context: Context): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return -1
        return (
            context.getSystemService(
                Context.POWER_SERVICE
            ) as PowerManager
            ).currentThermalStatus
    }

    private const val KB_PER_MB = 1024L
}
