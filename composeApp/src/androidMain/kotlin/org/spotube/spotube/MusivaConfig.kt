package org.spotube.spotube

object MusivaConfig {
    const val APP_NAME = "Musiva"
    const val CURRENT_VERSION = "1.0.0"

    // Aapki aane wali Musiva website ka link (banne ke baad yahan update kar denge)
    const val WEBSITE_URL = "https://musiva-app.netlify.app"
    const val DOWNLOAD_PAGE_URL = "$WEBSITE_URL/#download"

    // GitHub Auto-Update ke liye (apna GitHub Username aur Repo naam dalen)
    const val GITHUB_OWNER = "YOUR_GITHUB_USERNAME"
    const val GITHUB_REPO = "Musiva"
    const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    // Support Page ke Pay Now button ke liye apni UPI ID aur Naam dalen
    const val UPI_ID = "rshivamis267-2@oksbi"
    const val PAYEE_NAME = "Shiva Mishra"
}
