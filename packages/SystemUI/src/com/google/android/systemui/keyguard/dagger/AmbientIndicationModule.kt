package com.google.android.systemui.keyguard.dagger

import com.android.systemui.CoreStartable
import com.android.systemui.keyguard.shared.model.KeyguardSection
import com.android.systemui.keyguard.ui.view.layout.sections.KeyguardSectionsModule
import com.google.android.systemui.keyguard.AmbientIndicationCoreStartable
import com.google.android.systemui.keyguard.ui.view.layout.sections.DefaultAmbientIndicationAreaSection
import dagger.Binds
import dagger.Module
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap
import javax.inject.Named

@Module
interface AmbientIndicationModule {
    @Binds
    @IntoMap
    @ClassKey(AmbientIndicationCoreStartable::class)
    fun bindAmbientIndicationCoreStartable(impl: AmbientIndicationCoreStartable): CoreStartable

    @Binds
    @Named(KeyguardSectionsModule.KEYGUARD_AMBIENT_INDICATION_AREA_SECTION)
    fun bindAmbientIndicationAreaSection(impl: DefaultAmbientIndicationAreaSection): KeyguardSection
}
