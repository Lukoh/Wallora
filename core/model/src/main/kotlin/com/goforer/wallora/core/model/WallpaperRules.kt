package com.goforer.wallora.core.model

object WallpaperRules {
    fun fit(width: Int, height: Int): Pair<Int, Int> {
        require(width > 0 && height > 0 && width.toLong()*height <= 32_000_000L)
        return width to height
    }

    fun canRun(user: AuthSession, identity: String, periodic: Boolean, interval: AutoWallpaperInterval) =
        user.isAuthenticated && user.accountId.isNotBlank() && user.workIdentity == identity &&
            (!periodic || interval != AutoWallpaperInterval.OFF)

    fun candidates(items: List<Photo>, previous: String?): List<Photo> =
        items.distinctBy { it.id }.let { all -> all.filterNot { it.id == previous }.ifEmpty { all } }

    fun validCallback(expected: String, actual: String, route: String, received: String, age: Long) =
        expected.isNotBlank() && expected == actual && route == received && age in 0..600_000L &&
            expected.substringBefore('_') in setOf("signup", "login", "link")

    fun sample(width: Int, height: Int, w: Int, h: Int): Int {
        fit(w,h)
        var factor = 1
        while (width/2/factor >= w && height/2/factor >= h) factor *= 2
        return factor
    }
}
