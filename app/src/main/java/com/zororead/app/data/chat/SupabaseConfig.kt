package com.zororead.app.data.chat

/**
 * Paste your free Supabase project credentials here so ZoroRead connects
 * automatically with zero user setup (dev monitors all chats in Supabase Dashboard).
 *
 * Leave blank to run in instant Local Mode until you paste them in.
 */
object SupabaseConfig {
    const val SUPABASE_URL: String = "https://slxlvtpdaqkqniygklax.supabase.co"
    const val SUPABASE_ANON_KEY: String = "sb_publishable_xdl-Te2So4K1WSf55jk8Wg_tDeP9Y-r"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("http") && SUPABASE_ANON_KEY.length > 20
}
