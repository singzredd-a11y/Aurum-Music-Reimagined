val colors = rememberMaterialYouArtworkColors(
    artworkUrl = song.artworkUrl,
    songTitle = song.title,
    isDark = isSystemInDarkTheme() // or explicitly true
)

Card(
    colors = CardDefaults.cardColors(containerColor = colors.cardBackground)
) {
    Text("Title", color = colors.cardText)
}