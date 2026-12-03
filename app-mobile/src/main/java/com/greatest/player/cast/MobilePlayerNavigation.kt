package com.greatest.player.cast

import android.content.Context
import android.content.Intent
import com.greatest.player.core.player.PlayerNavigation
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Phone-app implementation of the player's control-strip navigation. */
class MobilePlayerNavigation(private val context: Context) : PlayerNavigation {

    override fun openGuide() {
        context.startActivity(
            Intent(context, com.greatest.player.guide.GuideActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun openHistory() {
        context.startActivity(
            Intent(context, com.greatest.player.MainActivity::class.java)
                .putExtra(com.greatest.player.EXTRA_TAB, "stats")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
object PlayerNavigationModule {

    @Provides
    @Singleton
    fun providePlayerNavigation(@ApplicationContext context: Context): PlayerNavigation =
        MobilePlayerNavigation(context)
}
