package com.fetchstore.shahid.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Url

interface CatalogApi {
    @GET
    suspend fun fetchCatalog(@Url url: String): CatalogPayload
}
