package top.xihale.bangumi.mini.shared.libnative.gif

import android.os.Build
import coil3.ComponentRegistry
import coil3.gif.GifDecoder
import coil3.svg.SvgDecoder

actual fun ComponentRegistry.Builder.addPlatformGifSupport() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        add(TwinklyAnimatedImageDecoder.Factory())
    } else {
        add(GifDecoder.Factory())
    }
    add(SvgDecoder.Factory())
}