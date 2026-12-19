import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/**
 * 从环境变量或仓库根目录 `.env` 生成 Bangumi OAuth 与 Douban 构建期常量。
 */
abstract class GenerateBuildSecretsTask : DefaultTask() {
    @get:Input
    @get:Optional
    abstract val envAppId: Property<String>

    @get:Input
    @get:Optional
    abstract val envAppSecret: Property<String>

    @get:Input
    @get:Optional
    abstract val envAppCallback: Property<String>

    @get:Input
    @get:Optional
    abstract val envDouBanApiKey: Property<String>

    @get:Input
    @get:Optional
    abstract val envDouBanKey: Property<String>

    @get:Input
    @get:Optional
    abstract val envDouBanUa: Property<String>

    @get:Input
    @get:Optional
    abstract val dotEnvContent: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val dotEnvValues = parseDotEnv(dotEnvContent.orNull.orEmpty())
        val resolvedAppId = resolveValue(envAppId.orNull, dotEnvValues[KEY_APP_ID], "")
        val resolvedAppSecret = resolveValue(envAppSecret.orNull, dotEnvValues[KEY_APP_SECRET], "")
        val resolvedAppCallback = resolveValue(
            envAppCallback.orNull,
            dotEnvValues[KEY_APP_CALLBACK],
            DEFAULT_CALLBACK,
        )
        val resolvedDouBanApiKey = resolveValue(envDouBanApiKey.orNull, dotEnvValues[KEY_DOUBAN_API_KEY], "")
        val resolvedDouBanKey = resolveValue(envDouBanKey.orNull, dotEnvValues[KEY_DOUBAN_KEY], "")
        val resolvedDouBanUa = resolveValue(envDouBanUa.orNull, dotEnvValues[KEY_DOUBAN_UA], "")

        if (resolvedAppId.isEmpty() || resolvedAppSecret.isEmpty()) {
            logger.warn(
                "BGM_APP_ID 或 BGM_APP_SECRET 未配置，OAuth 登录将无法使用。" +
                    "请在仓库根目录 .env 或环境变量中配置（参考 .env.example）。"
            )
        }

        if (resolvedDouBanApiKey.isEmpty() || resolvedDouBanKey.isEmpty() || resolvedDouBanUa.isEmpty()) {
            logger.warn(
                "DOUBAN_API_KEY、DOUBAN_KEY 或 DOUBAN_UA 未配置，豆瓣相关功能可能无法使用。" +
                    "请在仓库根目录 .env 或环境变量中配置（参考 .env.example）。"
            )
        }

        val targetFile = outputDir.get()
            .file("top/xihale/bangumi/mini/shared/data/constant/BuildSecrets.kt")
            .asFile
        targetFile.parentFile.mkdirs()
        targetFile.writeText(
            """
            package top.xihale.bangumi.mini.shared.data.constant

            /**
             * 由 Gradle 任务 `generateBuildSecrets` 生成的 Bangumi OAuth 与 Douban 凭据。
             */
            internal object BuildSecrets {
                const val BGM_APP_ID = "${resolvedAppId.escapeKotlinString()}"
                const val BGM_APP_SECRET = "${resolvedAppSecret.escapeKotlinString()}"
                const val BGM_APP_CALLBACK = "${resolvedAppCallback.escapeKotlinString()}"
                const val DOUBAN_API_KEY = "${resolvedDouBanApiKey.escapeKotlinString()}"
                const val DOUBAN_KEY = "${resolvedDouBanKey.escapeKotlinString()}"
                const val DOUBAN_UA = "${resolvedDouBanUa.escapeKotlinString()}"
            }
            """.trimIndent() + "\n"
        )
    }

    private fun resolveValue(envValue: String?, dotEnvValue: String?, defaultValue: String): String {
        val fromEnv = envValue?.trim().orEmpty()
        if (fromEnv.isNotEmpty()) return fromEnv
        val fromDotEnv = dotEnvValue?.trim().orEmpty()
        if (fromDotEnv.isNotEmpty()) return fromDotEnv
        return defaultValue
    }

    private fun String.escapeKotlinString(): String =
        replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace("\r", "")
            .replace("\n", "")

    private fun parseDotEnv(content: String): Map<String, String> =
        buildMap {
            content.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEach
                val sepIndex = line.indexOf('=')
                if (sepIndex <= 0) return@forEach
                val key = line.substring(0, sepIndex).trim()
                var value = line.substring(sepIndex + 1).trim()
                if (value.length >= 2 &&
                    ((value.startsWith('"') && value.endsWith('"')) ||
                        (value.startsWith('\'') && value.endsWith('\'')))
                ) {
                    value = value.substring(1, value.length - 1)
                }
                put(key, value)
            }
        }

    companion object {
        const val KEY_APP_ID = "BGM_APP_ID"
        const val KEY_APP_SECRET = "BGM_APP_SECRET"
        const val KEY_APP_CALLBACK = "BGM_APP_CALLBACK"
        const val KEY_DOUBAN_API_KEY = "DOUBAN_API_KEY"
        const val KEY_DOUBAN_KEY = "DOUBAN_KEY"
        const val KEY_DOUBAN_UA = "DOUBAN_UA"
        const val DEFAULT_CALLBACK = "bangumi://callback"
    }
}
