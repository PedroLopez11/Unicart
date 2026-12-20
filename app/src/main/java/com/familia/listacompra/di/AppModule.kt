package com.familia.listacompra.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.familia.listacompra.data.firebase.FirebaseAuthRepository
import com.familia.listacompra.data.firebase.FirestoreFamilyRepository
import com.familia.listacompra.data.firebase.FirestoreProductRepository
import com.familia.listacompra.data.firebase.FirestoreShoppingListRepository
import com.familia.listacompra.data.openfoodfacts.OpenFoodFactsRepository
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.FamilySnapshotRepository
import com.familia.listacompra.data.repository.ProductLookupRepository
import com.familia.listacompra.data.repository.ProductRepository
import com.familia.listacompra.data.repository.SettingsRepository
import com.familia.listacompra.data.repository.ShoppingListRepository
import com.familia.listacompra.data.settings.DataStoreFamilySnapshotRepository
import com.familia.listacompra.data.settings.DataStoreSettingsRepository
import com.familia.listacompra.notifications.FamilyNewsScheduler
import com.familia.listacompra.notifications.WorkManagerNewsScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("settings")

/**
 * Indica a Hilt cómo crear lo que necesitan los ViewModels. Estos piden las interfaces, así que
 * para cambiar Firebase por otra fuente de datos bastaría con cambiar este archivo.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    // Firestore guarda una copia local por defecto: la app sigue funcionando sin cobertura
    // y sincroniza los cambios al recuperarla.
    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideAuthRepository(auth: FirebaseAuth): AuthRepository = FirebaseAuthRepository(auth)

    @Provides
    @Singleton
    fun provideFamilyRepository(firestore: FirebaseFirestore): FamilyRepository =
        FirestoreFamilyRepository(firestore)

    @Provides
    @Singleton
    fun provideProductRepository(firestore: FirebaseFirestore): ProductRepository =
        FirestoreProductRepository(firestore)

    @Provides
    @Singleton
    fun provideProductLookupRepository(): ProductLookupRepository = OpenFoodFactsRepository()

    @Provides
    @Singleton
    fun provideShoppingListRepository(firestore: FirebaseFirestore): ShoppingListRepository =
        FirestoreShoppingListRepository(firestore)

    @Provides
    @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository =
        DataStoreSettingsRepository(context.settingsDataStore)

    @Provides
    @Singleton
    fun provideFamilySnapshotRepository(
        @ApplicationContext context: Context,
    ): FamilySnapshotRepository = DataStoreFamilySnapshotRepository(context.settingsDataStore)

    @Provides
    @Singleton
    fun provideFamilyNewsScheduler(@ApplicationContext context: Context): FamilyNewsScheduler =
        WorkManagerNewsScheduler(context)
}
