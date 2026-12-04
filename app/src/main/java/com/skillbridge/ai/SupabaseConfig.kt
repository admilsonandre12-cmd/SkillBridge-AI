
package com.skillbridge.ai

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth

object SupabaseConfig {

    val client = createSupabaseClient(
        supabaseUrl = "https://yncxhiemdxsiucmacmog.supabase.co",
        supabaseKey = "sb_publishable_Zd52Z6UfjVqCAFjtZHxFlQ_J5K_RV13"
    ) {
        install(Auth) {
            scheme = "skillbridge"
            host = "auth-callback"
        }
    }
}
