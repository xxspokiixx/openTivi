package com.greatest.player.core.di

import com.greatest.player.core.player.CastController
import com.greatest.player.core.player.PlayerNavigation
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Cast support is optional per app (S3 v0.4-chromecast): the mobile app binds a real
 * [CastController], the TV app binds none and injection resolves to an empty Optional.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CastOptionalModule {

    @BindsOptionalOf
    abstract fun castController(): CastController

    @BindsOptionalOf
    abstract fun playerNavigation(): PlayerNavigation
}
