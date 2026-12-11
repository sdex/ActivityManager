package com.sdex.activityrunner.search.ui

import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options

/** Coil model: the icon of an installed application. */
data class PackageIcon(val packageName: String)

/** Loads application icons off the main thread. */
class PackageIconFetcher(
    private val data: PackageIcon,
    private val options: Options,
    private val sizePx: Int,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val context = options.context
        val icon = context.packageManager.getApplicationIcon(data.packageName)
        return DrawableResult(
            // only bitmaps get into the memory cache
            drawable = icon.toBitmap(sizePx, sizePx).toDrawable(context.resources),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val sizePx: Int) : Fetcher.Factory<PackageIcon> {

        override fun create(data: PackageIcon, options: Options, imageLoader: ImageLoader) =
            PackageIconFetcher(data, options, sizePx)
    }

    class PackageIconKeyer : Keyer<PackageIcon> {

        override fun key(data: PackageIcon, options: Options) = "icon:${data.packageName}"
    }
}
