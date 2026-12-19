@file:Suppress("SpellCheckingInspection")

package com.xiaoyv.bangumi.shared.core.types

import androidx.annotation.StringDef
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.type_feature_discover
import com.xiaoyv.bangumi.core_resource.resources.type_feature_pm
import com.xiaoyv.bangumi.core_resource.resources.type_feature_process
import com.xiaoyv.bangumi.core_resource.resources.type_feature_profile
import com.xiaoyv.bangumi.core_resource.resources.type_feature_rank
import com.xiaoyv.bangumi.core_resource.resources.type_feature_schedule
import com.xiaoyv.bangumi.core_resource.resources.type_feature_subject_browser
import com.xiaoyv.bangumi.core_resource.resources.type_feature_tag
import com.xiaoyv.bangumi.core_resource.resources.type_feature_timeline
import com.xiaoyv.bangumi.core_resource.resources.type_feature_unset
import com.xiaoyv.bangumi.core_resource.resources.type_unknown
import org.jetbrains.compose.resources.StringResource

/**
 * Class: [FeatureType]
 *
 * @author why
 * @since 11/25/23
 */
@StringDef(
    FeatureType.TYPE_UNSET,
    FeatureType.TYPE_DEFAULT,
    FeatureType.TYPE_SCHEDULE,
    FeatureType.TYPE_RANK,
    FeatureType.TYPE_TRACKING,
    FeatureType.TYPE_DISCOVER,
    FeatureType.TYPE_PROFILE,
    FeatureType.TYPE_TIMELINE,
    FeatureType.TYPE_TAG,
    FeatureType.TYPE_SUBJECT_BROWSER,
    FeatureType.TYPE_HOME,
    FeatureType.TYPE_SMS
)
@Retention(AnnotationRetention.SOURCE)
annotation class FeatureType {
    companion object {
        const val TYPE_UNSET = "unset"
        const val TYPE_HOME = "home"
        const val TYPE_DEFAULT = "default"
        const val TYPE_RANK = "rank"
        const val TYPE_TRACKING = "process"
        const val TYPE_SCHEDULE = "schedule"
        const val TYPE_DISCOVER = "discover"
        const val TYPE_PROFILE = "profile"
        const val TYPE_TIMELINE = "timeline"
        const val TYPE_TAG = "tag"
        const val TYPE_SUBJECT_BROWSER = "subject_browser"
        const val TYPE_SMS = "pm"

        fun name(@FeatureType type: String): StringResource {
            return when (type) {
                TYPE_UNSET -> Res.string.type_feature_unset
                TYPE_SCHEDULE -> Res.string.type_feature_schedule
                TYPE_RANK -> Res.string.type_feature_rank
                TYPE_TRACKING -> Res.string.type_feature_process
                TYPE_DISCOVER -> Res.string.type_feature_discover
                TYPE_PROFILE -> Res.string.type_feature_profile
                TYPE_TIMELINE -> Res.string.type_feature_timeline
                TYPE_TAG -> Res.string.type_feature_tag
                TYPE_SUBJECT_BROWSER -> Res.string.type_feature_subject_browser
                TYPE_SMS -> Res.string.type_feature_pm
                else -> Res.string.type_unknown
            }
        }
    }
}