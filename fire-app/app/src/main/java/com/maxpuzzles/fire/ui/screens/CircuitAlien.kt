package com.maxpuzzles.fire.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.maxpuzzles.fire.R

internal data class CircuitAlien(
    val chapter: Int,
    val name: String,
    @DrawableRes val image: Int,
    val words: List<String>,
    val accent: Color,
    val introMessages: List<String>,
    val winMessages: List<String>,
) {
    fun intro(playerName: String = "", hiddenMode: Boolean = false): String {
        if (hiddenMode) {
            val prefix = playerName.takeIf(String::isNotBlank)?.let { "$it, " }.orEmpty()
            return "${prefix}this is Hidden Mode! You won't see if you're right or wrong until the end. Think carefully!"
        }
        val base = introMessages[(chapter - 1) % introMessages.size]
        return if (playerName.isBlank()) base else "Hey $playerName! $base"
    }

    fun win(playerName: String = ""): String {
        val base = winMessages[(chapter - 1) % winMessages.size]
        return if (playerName.isBlank()) base else "$base Way to go, $playerName!"
    }
}

internal val circuitAliens = listOf(
    CircuitAlien(1, "Bob", R.drawable.alien_bob, listOf("Squishy", "Bouncy", "Friendly"), Color(0xFF4ADE80),
        listOf("Boing! Let's bounce through this!", "Squish squash, you've got this!", "I believe in you, friend!", "Ready to bounce to victory?", "Let's squish this puzzle together!"),
        listOf("Boing boing! You bounced right through it!", "Squishy hugs for my clever friend!", "You did it! I'm bouncing with joy!", "Squish-tastic work, buddy!", "My bouncy heart is so happy for you!")),
    CircuitAlien(2, "Blink", R.drawable.alien_blink, listOf("Wobbly", "Wavy", "Giggly"), Color(0xFF60A5FA),
        listOf("Hehe! This is gonna be fun!", "Wobble wobble, let's go!", "Wave hello to victory!", "Giggle time! You can do it!", "Let's wiggle through this one!"),
        listOf("Hehehe! You're so clever!", "Wobbly-wonderful work!", "I'm giggling with happiness!", "You made me wiggle with joy!", "Wavy high-five for the win!")),
    CircuitAlien(3, "Drift", R.drawable.alien_drift, listOf("Floaty", "Glowy", "Slimy"), Color(0xFFC084FC),
        listOf("Float with me to the finish!", "Let your brain glow bright!", "Drift through this puzzle smoothly!", "Shine on, puzzle master!", "Glide along the right path!"),
        listOf("You floated through beautifully...", "Your mind glows so bright!", "Drifting to victory... lovely.", "You shine like the stars above.", "Smooth as slime, well done.")),
    CircuitAlien(4, "Fuzz", R.drawable.alien_fuzz, listOf("Fluffy", "Crazy", "Ticklish"), Color(0xFFFB923C),
        listOf("Fluff yeah! Let's do this!", "This is gonna be crazy fun!", "Tickle those brain cells!", "Get fuzzy with it!", "Wild and fluffy, here we go!"),
        listOf("FLUFF YEAH! You did it!", "That was crazy awesome!", "You tickled that puzzle into submission!", "Fuzzy high-five! Amazing!", "Wild! Incredible! FLUFFY!")),
    CircuitAlien(5, "Prism", R.drawable.alien_prism, listOf("Sparkly", "Shiny", "Magical"), Color(0xFFF472B6),
        listOf("Sparkle your way to victory!", "Make some magic happen!", "Shine bright like a crystal!", "Your brain is sparkling today!", "Time for some shiny problem solving!"),
        listOf("You sparkled magnificently!", "Pure magic! Simply dazzling!", "You shine brighter than any crystal!", "What a sparkling performance!", "Magical! Truly magical!")),
    CircuitAlien(6, "Nova", R.drawable.alien_nova, listOf("Glowing", "Warm", "Giggly"), Color(0xFFFBBF24),
        listOf("Let's light up this puzzle!", "Warm wishes for a great solve!", "Glow for it, superstar!", "Tee-hee! You're gonna shine!", "Radiate that brain power!"),
        listOf("You lit up the whole puzzle!", "Warm fuzzy feelings for you!", "Tee-hee! You're a superstar!", "You radiated pure brilliance!", "Glowing with pride for you!")),
    CircuitAlien(7, "Clicker", R.drawable.alien_clicker, listOf("Snappy", "Crunchy", "Cheeky"), Color(0xFFF87171),
        listOf("Click click! Let's get snappy!", "Crunch those numbers, friend!", "Snap to it, puzzle solver!", "Feeling cheeky? Let's win this!", "Pinch this puzzle into shape!"),
        listOf("Click click! Snappy work!", "You crunched it perfectly!", "Now THAT'S what I call cheeky genius!", "Pinch me, that was amazing!", "Snap snap snap! Victory claps!")),
    CircuitAlien(8, "Bolt", R.drawable.alien_bolt, listOf("Beepy", "Zippy", "Brainy"), Color(0xFF2DD4BF),
        listOf("Beep boop! Calculating success!", "Zip through this at lightning speed!", "Engage brainy mode!", "Processing... You will win!", "Zap! Power up that brain!"),
        listOf("BEEP BOOP! Success confirmed!", "Zip zap! Lightning fast solve!", "Brain power at maximum! Well done!", "Processing complete: You are awesome!", "Zzzap! Electrifying performance!")),
    CircuitAlien(9, "Sage", R.drawable.alien_sage, listOf("Mysterious", "Flowy", "Ancient"), Color(0xFF94A3B8),
        listOf("The ancient wisdom flows through you.", "Mystery awaits... embrace it.", "Let knowledge flow like water.", "Wise one, the path reveals itself.", "Ancient secrets guide your way."),
        listOf("The wisdom within you shines bright.", "Mysterious and magnificent...", "The ancients would be proud.", "Your mind flows like a gentle river.", "Enlightenment achieved, wise one.")),
    CircuitAlien(10, "Bibomic", R.drawable.alien_bibomic, listOf("Legendary", "Golden", "Ultimate"), Color(0xFFFCD34D),
        listOf("Legends are made here!", "Go for gold, champion!", "This is your ultimate moment!", "Legendary solver, show your power!", "The golden victory awaits you!"),
        listOf("LEGENDARY! A true champion!", "Golden perfection! You're incredible!", "The ultimate victory is yours!", "A legend has been born today!", "Pure gold! Absolutely magnificent!")),
)

internal fun circuitAlien(chapter: Int): CircuitAlien = circuitAliens[(chapter - 1).coerceIn(0, 9)]
