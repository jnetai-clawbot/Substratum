package com.jnetai.substratum

import android.graphics.*
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.os.Bundle
import android.widget.ImageView
import android.widget.ScrollView
import android.content.Intent
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*
import java.util.*
import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build

class MainActivity : AppCompatActivity() {
    companion object {
        const val TAG = "Substratum"
        const val CURRENT_VERSION = "1.0.0"
        const val GITHUB_REPO = "jnetai-clawbot/Substratum"
    }

    private lateinit var gameView: GameView
    private lateinit var aboutButton: Button
    private lateinit var scoreText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF0A0A1A.toInt()
        window.navigationBarColor = 0xFF0A0A1A.toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0A0A1A.toInt())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        scoreText = TextView(this).apply {
            text = "Depth: 0m"
            setTextColor(0xFF00FF88.toInt())
            textSize = 18f
            setPadding(32, 32, 32, 8)
            typeface = Typeface.MONOSPACE
        }

        gameView = GameView(this, ::updateScore)

        val buttonBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(16, 8, 16, 48)
        }

        val restartBtn = Button(this).apply {
            text = "Restart"
            setBackgroundColor(0xFF1A2A3A.toInt())
            setTextColor(0xFFCCCCCC.toInt())
            textSize = 14f
            minHeight = 0
            minimumHeight = 80
            setPadding(24, 12, 24, 12)
            setOnClickListener { gameView.restart() }
        }

        aboutButton = Button(this).apply {
            text = "About"
            setBackgroundColor(0xFF1A2A3A.toInt())
            setTextColor(0xFF00FF88.toInt())
            textSize = 14f
            minHeight = 0
            minimumHeight = 80
            setPadding(24, 12, 24, 12)
            setOnClickListener { showAbout() }
        }

        buttonBar.addView(restartBtn)
        val spacer = View(this).apply { layoutParams = LinearLayout.LayoutParams(32, 0) }
        buttonBar.addView(spacer)
        buttonBar.addView(aboutButton)

        root.addView(scoreText)
        root.addView(gameView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(buttonBar)
        setContentView(root)
    }

    private fun updateScore(depth: Int) {
        runOnUiThread {
            scoreText.text = "Depth: ${depth}m"
        }
    }

    private fun showAbout() {
        val builder = AlertDialog.Builder(this, R.style.AboutDialogTheme)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 32)
            setBackgroundColor(0xFF151528.toInt())
        }

        layout.addView(TextView(this).apply {
            text = "Substratum"
            setTextColor(0xFF00FF88.toInt())
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 8)
        })

        layout.addView(TextView(this).apply {
            text = "Made by jnetai.com"
            setTextColor(0xFF888899.toInt())
            textSize = 14f
            setPadding(0, 0, 0, 16)
        })

        layout.addView(TextView(this).apply {
            text = "Version $CURRENT_VERSION"
            setTextColor(0xFFCCCCCC.toInt())
            textSize = 16f
            setPadding(0, 0, 0, 24)
        })

        val checkBtn = Button(this).apply {
            text = "Check for Update"
            setBackgroundColor(0xFF006644.toInt())
            setTextColor(0xFF00FF88.toInt())
            textSize = 15f
            minimumHeight = 96
            setPadding(32, 16, 32, 16)
            val btn = this
            setOnClickListener {
                btn.isEnabled = false
                btn.text = "Checking..."
                checkForUpdate { result ->
                    runOnUiThread {
                        btn.text = result
                        btn.isEnabled = true
                    }
                }
            }
        }
        layout.addView(checkBtn)

        layout.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 24)
        })

        val shareBtn = Button(this).apply {
            text = "Share App"
            setBackgroundColor(0xFF234A6A.toInt())
            setTextColor(0xFF00CCFF.toInt())
            textSize = 15f
            minimumHeight = 96
            setPadding(32, 16, 32, 16)
            setOnClickListener {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Substratum")
                    putExtra(Intent.EXTRA_TEXT, getString(R.string.share_message))
                }
                startActivity(Intent.createChooser(intent, "Share via"))
            }
        }
        layout.addView(shareBtn)

        val scrollView = ScrollView(this).apply {
            addView(layout)
        }

        builder.setView(scrollView)
            .setPositiveButton("Close") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun checkForUpdate(callback: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL("https://api.github.com/repos/$GITHUB_REPO/releases/latest")
                val conn = url.openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
                conn.connectTimeout = 8000
                conn.readTimeout = 8000

                val response = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val latestTag = json.getString("tag_name").removePrefix("v")

                if (latestTag != CURRENT_VERSION) {
                    callback("New version $latestTag available!")
                } else {
                    callback("You're up to date!")
                }
            } catch (e: Exception) {
                callback("Could not check updates: ${e.message}")
            }
        }
    }
}

class GameView(context: Context, private val scoreCallback: (Int) -> Unit) : View(context) {
    companion object {
        const val TAG = "GameView"
        const val COL_WIDTH = 20f
        const val DRILL_SPEED = 0.08f
        const val MOVE_SPEED = 0.12f
        const val BASE_OXYGEN_DRAIN = 0.0012f
        const val BASE_HEAT_GAIN = 0.0008f
        const val MAX_HEAT = 100f
        const val MAX_OXYGEN = 100f
        const val HEAT_DAMAGE_THRESHOLD = 80f
        const val OXYGEN_DAMAGE_THRESHOLD = 20f
        const val COLUMN_COUNT = 18
    }

    enum class Biome(val minDepth: Int, val rockColor: Int, val bgColor: Int, val accentColor: Int) {
        STONE(0, 0xFF334455.toInt(), 0xFF0A0A1A.toInt(), 0xFFAA44FF.toInt()),
        LAVA(200, 0xFF553322.toInt(), 0xFF1A0808.toInt(), 0xFFFF5533.toInt()),
        CRYSTAL(500, 0xFF224455.toInt(), 0xFF081020.toInt(), 0xFF00DDFF.toInt()),
        GRAVITY(800, 0xFF332244.toInt(), 0xFF100818.toInt(), 0xFFCC66FF.toInt())
    }

    private var depth = 0f
    private var playerCol = COLUMN_COUNT / 2f
    private var heat = 0f
    private var oxygen = MAX_OXYGEN
    private var integrity = 100f
    private var score = 0
    private var gameOver = false
    private var gameOverReason = ""
    private var currentBiome = Biome.STONE
    private val random = Random()
    private val particles = mutableListOf<DigParticle>()
    private val collectibles = mutableListOf<Collectible>()
    private var lastCollectibleSpawn = 0f
    private var civilizationDepth = 0
    private var civilizationFound = false
    private var fossilsFound = 0
    private var tapLeft = false
    private var tapRight = false
    private var driftVelocity = 0f
    private var gravityFlipped = false
    private var gravityFlipTimer = 0f
    private var shakeAmount = 0f
    private var messageText = ""
    private var messageTimer = 0
    private var screenColumns = Array(COLUMN_COUNT) { ColumnData() }
    private var drillGlow = 0f

    private val bgPaint = Paint().apply { style = Paint.Style.FILL }
    private val rockPaint = Paint().apply { style = Paint.Style.FILL }
    private val playerPaint = Paint().apply { color = 0xFFAA44FF.toInt(); style = Paint.Style.FILL }
    private val playerGlow = Paint().apply { color = 0x33AA44FF.toInt(); style = Paint.Style.FILL }
    private val drillPaint = Paint().apply { color = 0xFFFFAA44.toInt(); style = Paint.Style.FILL }
    private val particlePaint = Paint().apply { style = Paint.Style.FILL }
    private val hudPaint = Paint().apply { color = 0xFFCCCCCC.toInt(); textSize = 28f; typeface = Typeface.MONOSPACE; isAntiAlias = true }
    private val barBgPaint = Paint().apply { color = 0xFF222233.toInt(); style = Paint.Style.FILL }
    private val heatPaint = Paint().apply { style = Paint.Style.FILL }
    private val oxyPaint = Paint().apply { style = Paint.Style.FILL }
    private val intPaint = Paint().apply { style = Paint.Style.FILL }
    private val messagePaint = Paint().apply { color = 0xFFFFDD66.toInt(); textSize = 32f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }

    init {
        for (i in 0 until COLUMN_COUNT) {
            screenColumns[i] = ColumnData().apply {
                offset = 0f
                nextRock = 0f
                rockWidth = 3f + random.nextFloat() * 3f
            }
        }
        lastCollectibleSpawn = 0f
    }

    private fun getBiome(): Biome = when {
        depth >= Biome.GRAVITY.minDepth -> Biome.GRAVITY
        depth >= Biome.CRYSTAL.minDepth -> Biome.CRYSTAL
        depth >= Biome.LAVA.minDepth -> Biome.LAVA
        else -> Biome.STONE
    }

    private fun lerpColor(c1: Int, c2: Int, t: Float): Int {
        val a1 = (c1 shr 24) and 0xFF
        val r1 = (c1 shr 16) and 0xFF
        val g1 = (c1 shr 8) and 0xFF
        val b1 = c1 and 0xFF
        val a2 = (c2 shr 24) and 0xFF
        val r2 = (c2 shr 16) and 0xFF
        val g2 = (c2 shr 8) and 0xFF
        val b2 = c2 and 0xFF
        val a = (a1 + (a2 - a1) * t).toInt()
        val r = (r1 + (r2 - r1) * t).toInt()
        val g = (g1 + (g2 - g1) * t).toInt()
        val b = (b1 + (b2 - b1) * t).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun biomeTransitionBlend(): Float {
        val zones = listOf(0f, 200f, 500f, 800f)
        val current = depth
        for (i in 0 until zones.size - 1) {
            if (current >= zones[i] && current < zones[i + 1]) {
                val range = zones[i + 1] - zones[i]
                val progress = ((current - zones[i]) / range).coerceIn(0f, 1f)
                val blend = 50f
                return if (current - zones[i] < blend) (current - zones[i]) / blend
                else if (zones[i + 1] - current < blend) 1f - (zones[i + 1] - current) / blend
                else 1f
            }
        }
        return 1f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver) {
            if (event.action == MotionEvent.ACTION_DOWN) restart()
            return true
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val halfW = width / 2f
                tapLeft = event.x < halfW
                tapRight = event.x >= halfW
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                tapLeft = false
                tapRight = false
            }
        }
        return true
    }

    private val gameLoop = object : Runnable {
        override fun run() {
            if (!gameOver) update()
            invalidate()
            postDelayed(this, 16)
        }
    }

    init {
        post(gameLoop)
    }

    private fun update() {
        if (gameOver) return

        drillGlow = (drillGlow + 0.15f) % (PI.toFloat() * 2f)

        val biome = getBiome()
        if (biome != currentBiome) {
            currentBiome = biome
            messageText = when (biome) {
                Biome.STONE -> "Stone Layer"
                Biome.LAVA -> "Lava Oceans!"
                Biome.CRYSTAL -> "Crystal Forests!"
                Biome.GRAVITY -> "Inverted Gravity!"
                else -> ""
            }
            messageTimer = 90
        }

        val depthMultiplier = 1f + depth * 0.002f
        val heatGain = BASE_HEAT_GAIN * depthMultiplier
        val oxygenDrain = BASE_OXYGEN_DRAIN * depthMultiplier

        if (tapLeft) {
            playerCol -= MOVE_SPEED
            heat += heatGain * 2f
            oxygen -= oxygenDrain * 2f
            spawnDigParticles(-1f)
            driftVelocity = -0.03f
        } else if (tapRight) {
            playerCol += MOVE_SPEED
            heat += heatGain * 2f
            oxygen -= oxygenDrain * 2f
            spawnDigParticles(1f)
            driftVelocity = 0.03f
        } else {
            driftVelocity *= 0.92f
            playerCol += driftVelocity
        }

        depth += DRILL_SPEED

        if (currentBiome == Biome.GRAVITY) {
            gravityFlipTimer += 1f
            if (gravityFlipTimer > 300f + random.nextFloat() * 300f) {
                gravityFlipped = !gravityFlipped
                gravityFlipTimer = 0f
                messageText = if (gravityFlipped) "Gravity Inverted!" else "Gravity Restored"
                messageTimer = 60
            }
            if (gravityFlipped) {
                playerCol += (random.nextFloat() - 0.5f) * 0.04f
            }
        }

        heat += heatGain * 0.3f
        oxygen -= oxygenDrain

        if (heat > HEAT_DAMAGE_THRESHOLD) {
            integrity -= (heat - HEAT_DAMAGE_THRESHOLD) * 0.05f
            shakeAmount = (heat - HEAT_DAMAGE_THRESHOLD) / MAX_HEAT * 8f
        } else {
            shakeAmount *= 0.9f
        }
        if (oxygen < OXYGEN_DAMAGE_THRESHOLD) {
            integrity -= (OXYGEN_DAMAGE_THRESHOLD - oxygen) * 0.08f
        }

        heat = (heat * 0.999f).coerceIn(0f, MAX_HEAT)
        if (oxygen <= 0) {
            oxygen = 0f
            integrity -= 0.3f
        }
        integrity = integrity.coerceIn(0f, 100f)

        playerCol += (random.nextFloat() - 0.5f) * 0.008f * depthMultiplier
        playerCol = playerCol.coerceIn(0.5f, COLUMN_COUNT - 1.5f)

        if (currentBiome == Biome.LAVA) {
            heat += heatGain * 1.5f
            integrity -= 0.04f
        }

        updateParticles()
        updateColumns()
        updateCollectibles()

        if (random.nextFloat() < 0.0015f) {
            spawnCollectible()
        }
        if (depth > 150 && !civilizationFound && random.nextFloat() < 0.0003f) {
            civilizationDepth = depth.toInt()
            civilizationFound = true
            score += 5000
            messageText = "Underground Civilization! +5000"
            messageTimer = 120
            integrity = minOf(100f, integrity + 20f)
        }
        if (depth > 100 && depth > lastCollectibleSpawn + (400f + random.nextFloat() * 400f)) {
            spawnFossil()
        }

        if (messageTimer > 0) messageTimer--

        if (heat <= 0) heat = 1f
        if (oxygen <= 0) oxygen = 0f

        if (integrity <= 0) {
            gameOver = true
            gameOverReason = "Structural collapse!"
        } else if (heat >= MAX_HEAT) {
            gameOver = true
            gameOverReason = "Melted from heat!"
        }
    }

    private fun spawnDigParticles(dir: Float) {
        val col = playerCol + dir * 0.5f + (random.nextFloat() - 0.5f) * 0.3f
        val rockCol = when (currentBiome) {
            Biome.STONE -> 0xFF557788.toInt()
            Biome.LAVA -> 0xFF884433.toInt()
            Biome.CRYSTAL -> 0xFF44AACC.toInt()
            Biome.GRAVITY -> 0xFF664488.toInt()
        }
        for (i in 0 until 3) {
            particles.add(DigParticle(
                x = col + (random.nextFloat() - 0.5f) * 0.4f,
                y = depth + random.nextFloat() * 0.15f + if (gravityFlipped) -0.1f else 0.4f,
                vx = dir * (1f + random.nextFloat() * 2f) + (random.nextFloat() - 0.5f) * 0.5f,
                vy = (random.nextFloat() - 0.2f) * 1.5f + if (gravityFlipped) -2f else 2f,
                color = rockCol,
                life = 20f + random.nextFloat() * 20f
            ))
        }
    }

    private fun updateParticles() {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * 0.016f
            p.y += p.vy * 0.016f
            p.vy += if (gravityFlipped) -0.1f else 0.1f
            p.vx *= 0.98f
            p.life -= 1f
            if (p.life <= 0 || p.y > depth + 3f || p.y < depth - 3f) iter.remove()
        }
    }

    private fun updateColumns() {
        for (i in 0 until COLUMN_COUNT) {
            val col = screenColumns[i]
            col.offset += MOVE_SPEED * if (tapLeft) 0.05f else if (tapRight) -0.05f else 0f
            col.offset *= 0.95f
            col.lastOffset = col.offset

            if (depth > col.nextRock) {
                col.nextRock = depth + 0.2f + random.nextFloat() * 1.5f
                col.rockWidth = 0.4f + random.nextFloat() * 0.8f
            }

            if (random.nextFloat() < 0.003f) {
                col.rockWidth += (random.nextFloat() - 0.5f) * 0.3f
                col.rockWidth = col.rockWidth.coerceIn(0.2f, 1.2f)
            }
        }
    }

    private fun updateCollectibles() {
        val iter = collectibles.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            val dx = playerCol - c.col
            val dy = depth - c.depth
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 0.5f) {
                when (c.type) {
                    CollectibleType.MINERAL -> {
                        score += (100 + (depth * 0.5f).toInt())
                        messageText = "+Score!"
                        messageTimer = 30
                        spawnPickupParticles(c.col, c.depth, 0xFFFFDD44.toInt())
                    }
                    CollectibleType.FOSSIL -> {
                        fossilsFound++
                        score += 1000
                        messageText = "Alien Fossil! +1000"
                        messageTimer = 60
                        spawnPickupParticles(c.col, c.depth, 0xFF44DDFF.toInt())
                    }
                    CollectibleType.CRYSTAL -> {
                        heat = (heat - 15f).coerceIn(0f, MAX_HEAT)
                        messageText = "Cooling Crystal!"
                        messageTimer = 30
                        spawnPickupParticles(c.col, c.depth, 0xFF00DDFF.toInt())
                    }
                    CollectibleType.REPAIR -> {
                        integrity = minOf(100f, integrity + 25f)
                        messageText = "Structural Repair!"
                        messageTimer = 30
                        spawnPickupParticles(c.col, c.depth, 0xFF44FF44.toInt())
                    }
                }
                iter.remove()
                continue
            }
            if (c.depth < depth - 2f) {
                iter.remove()
            }
        }
    }

    private fun spawnPickupParticles(col: Float, depth: Float, color: Int) {
        for (i in 0 until 8) {
            val angle = random.nextFloat() * PI.toFloat() * 2f
            val speed = 1f + random.nextFloat() * 4f
            particles.add(DigParticle(
                x = col, y = depth,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                color = color,
                life = 30f
            ))
        }
    }

    private fun spawnCollectible() {
        val col = random.nextFloat() * (COLUMN_COUNT - 1)
        val type = when {
            currentBiome == Biome.CRYSTAL && random.nextFloat() < 0.3f -> CollectibleType.CRYSTAL
            random.nextFloat() < 0.08f -> CollectibleType.REPAIR
            else -> CollectibleType.MINERAL
        }
        collectibles.add(Collectible(col, depth + 0.5f + random.nextFloat() * 1.5f, type))
        lastCollectibleSpawn = depth
    }

    private fun spawnFossil() {
        val col = 1f + random.nextFloat() * (COLUMN_COUNT - 2)
        collectibles.add(Collectible(col, depth + 0.5f + random.nextFloat() * 1.5f, CollectibleType.FOSSIL))
        lastCollectibleSpawn = depth
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val shakeX = if (shakeAmount > 0.5f) (random.nextFloat() - 0.5f) * shakeAmount else 0f
        val shakeY = if (shakeAmount > 0.5f) (random.nextFloat() - 0.5f) * shakeAmount else 0f

        canvas.save()
        canvas.translate(shakeX, shakeY)

        val biome = currentBiome
        val blend = biomeTransitionBlend()
        val bgColor = bgPaint.color
        bgPaint.color = if (blend < 1f) {
            val nextBiome = when (biome) {
                Biome.STONE -> Biome.LAVA
                Biome.LAVA -> Biome.CRYSTAL
                Biome.CRYSTAL -> Biome.GRAVITY
                Biome.GRAVITY -> Biome.GRAVITY
            }
            lerpColor(biome.bgColor, nextBiome.bgColor, blend)
        } else biome.bgColor
        canvas.drawRect(-20f, -20f, w + 20f, h + 20f, bgPaint)

        val tileW = w / COLUMN_COUNT
        val drillY = if (gravityFlipped) h * 0.15f else h * 0.7f

        for (i in 0 until COLUMN_COUNT) {
            val colX = i * tileW + screenColumns[i].offset * tileW
            val rockW = screenColumns[i].rockWidth * tileW * 0.5f
            if (rockW < 1f) continue

            val rockColor = when (biome) {
                Biome.STONE -> 0xFF334455.toInt()
                Biome.LAVA -> 0xFF553322.toInt()
                Biome.CRYSTAL -> 0xFF224455.toInt()
                Biome.GRAVITY -> 0xFF332244.toInt()
            }
            rockPaint.color = rockColor

            if (gravityFlipped) {
                canvas.drawRect(colX - rockW, 0f, colX + rockW, drillY - tileW * 0.5f, rockPaint)
            } else {
                canvas.drawRect(colX - rockW, drillY + tileW * 0.5f, colX + rockW, h + 20f, rockPaint)
            }

            if (biome == Biome.LAVA && random.nextFloat() < 0.3f) {
                val lavaPaint = Paint().apply {
                    color = 0xCCFF4422.toInt()
                    style = Paint.Style.FILL
                    alpha = 80 + random.nextInt(40)
                }
                val lx = colX + (random.nextFloat() - 0.5f) * rockW * 0.6f
                if (gravityFlipped) {
                    canvas.drawCircle(lx, drillY - tileW * 0.7f, rockW * 0.3f, lavaPaint)
                } else {
                    canvas.drawCircle(lx, drillY + tileW * 0.7f, rockW * 0.3f, lavaPaint)
                }
            }
        }

        for (p in particles) {
            val screenY = if (gravityFlipped) {
                h * 0.15f + (depth - p.y) * tileW * 0.5f
            } else {
                drillY + (p.y - depth) * tileW * 0.5f
            }
            val screenX = p.x * tileW
            val alpha = (p.life / 40f * 255).toInt().coerceIn(0, 255)
            particlePaint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
            particlePaint.alpha = alpha
            val size = tileW * 0.08f * (p.life / 40f)
            canvas.drawCircle(screenX, screenY, size, particlePaint)
        }

        for (c in collectibles) {
            val screenY = if (gravityFlipped) {
                h * 0.15f + (depth - c.depth) * tileW * 0.5f
            } else {
                drillY + (c.depth - depth) * tileW * 0.5f
            }
            if (screenY < -20 || screenY > h + 20) continue
            val screenX = c.col * tileW

            val colColor = when (c.type) {
                CollectibleType.MINERAL -> 0xFFFFDD44.toInt()
                CollectibleType.FOSSIL -> 0xFF44DDFF.toInt()
                CollectibleType.CRYSTAL -> 0xFF00DDFF.toInt()
                CollectibleType.REPAIR -> 0xFF44FF44.toInt()
            }
            val glowPaint = Paint().apply { color = colColor and 0x33FFFFFF; style = Paint.Style.FILL }
            val itemPaint = Paint().apply { color = colColor; style = Paint.Style.FILL }

            val r = tileW * 0.2f
            canvas.drawCircle(screenX, screenY, r * 2f, glowPaint)
            canvas.drawCircle(screenX, screenY, r, itemPaint)
        }

        val playerScreenX = playerCol * tileW
        val glowPulse = (sin(drillGlow) * 0.3f + 0.7f)

        playerGlow.color = (0xFFAA44FF.toInt() and 0x00FFFFFF) or ((glowPulse * 80).toInt() shl 24)
        canvas.drawCircle(playerScreenX, drillY, tileW * 0.6f, playerGlow)

        playerPaint.color = 0xFFAA44FF.toInt()
        canvas.drawCircle(playerScreenX, drillY, tileW * 0.22f, playerPaint)

        drillPaint.color = 0xFFFFAA44.toInt()
        val drillR = tileW * 0.18f
        val drillOffset = if (gravityFlipped) -tileW * 0.25f else tileW * 0.25f
        canvas.drawCircle(playerScreenX, drillY + drillOffset, drillR, drillPaint)

        if (tapLeft || tapRight) {
            val sparkColor = Paint().apply { color = 0xFFFFCC66.toInt(); style = Paint.Style.FILL }
            val spx = playerScreenX + (if (tapLeft) -tileW * 0.3f else tileW * 0.3f)
            canvas.drawCircle(spx, drillY + drillOffset, tileW * 0.04f, sparkColor)
        }

        canvas.restore()

        val hudTop = 8f
        val barHeight = 16f
        val barWidth = (w - 32f) / 3f

        canvas.drawRect(16f, hudTop, 16f + barWidth, hudTop + barHeight, barBgPaint)
        heatPaint.color = when { heat > 80 -> 0xFFFF4444.toInt(); heat > 50 -> 0xFFFFAA44.toInt(); else -> 0xFF44FF44.toInt() }
        canvas.drawRect(16f, hudTop, 16f + barWidth * (heat / MAX_HEAT), hudTop + barHeight, heatPaint)
        hudPaint.textSize = 20f
        hudPaint.color = 0xFFCCCCCC.toInt()
        canvas.drawText("Heat", 16f, hudTop + barHeight + 18f, hudPaint)

        val oxyX = 16f + barWidth + 8f
        canvas.drawRect(oxyX, hudTop, oxyX + barWidth, hudTop + barHeight, barBgPaint)
        oxyPaint.color = when { oxygen < 20 -> 0xFFFF4444.toInt(); oxygen < 50 -> 0xFFFFAA44.toInt(); else -> 0xFF44AAFF.toInt() }
        canvas.drawRect(oxyX, hudTop, oxyX + barWidth * (oxygen / MAX_OXYGEN), hudTop + barHeight, oxyPaint)
        canvas.drawText("Oxygen", oxyX, hudTop + barHeight + 18f, hudPaint)

        val intX = oxyX + barWidth + 8f
        canvas.drawRect(intX, hudTop, intX + barWidth, hudTop + barHeight, barBgPaint)
        intPaint.color = when { integrity < 30 -> 0xFFFF4444.toInt(); integrity < 60 -> 0xFFFFAA44.toInt(); else -> 0xFFAA44FF.toInt() }
        canvas.drawRect(intX, hudTop, intX + barWidth * (integrity / 100f), hudTop + barHeight, intPaint)
        canvas.drawText("Integrity", intX, hudTop + barHeight + 18f, hudPaint)

        hudPaint.textSize = 24f
        hudPaint.color = 0xFFFFDD44.toInt()
        canvas.drawText("Score: $score", 16f, hudTop + barHeight + 50f, hudPaint)
        canvas.drawText("Fossils: $fossilsFound", w / 2f + 16f, hudTop + barHeight + 50f, hudPaint)

        if (messageTimer > 0 && messageText.isNotEmpty()) {
            val msgAlpha = if (messageTimer < 20) (messageTimer / 20f * 255).toInt() else 255
            messagePaint.alpha = msgAlpha
            canvas.drawText(messageText, w / 2f, h * 0.5f - 60f, messagePaint)
        }

        if (gameOver) {
            val overlay = Paint().apply { color = 0xBB000000.toInt(); style = Paint.Style.FILL }
            canvas.drawRect(0f, 0f, w, h, overlay)
            val goPaint = Paint().apply {
                color = 0xFFFF4444.toInt()
                textSize = 48f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(gameOverReason, w / 2f, h / 2f - 60f, goPaint)
            canvas.drawText("Game Over", w / 2f, h / 2f - 10f, goPaint)
            goPaint.color = 0xFFCCCCCC.toInt()
            goPaint.textSize = 32f
            canvas.drawText("Depth: ${depth.toInt()}m", w / 2f, h / 2f + 40f, goPaint)
            canvas.drawText("Score: $score", w / 2f, h / 2f + 80f, goPaint)
            goPaint.textSize = 28f
            canvas.drawText("Tap to Restart", w / 2f, h / 2f + 130f, goPaint)
        }

        val biomeLabel = when (currentBiome) {
            Biome.STONE -> "Stone Layer"
            Biome.LAVA -> "Lava Oceans"
            Biome.CRYSTAL -> "Crystal Forests"
            Biome.GRAVITY -> "Inversion Zone"
            else -> ""
        }
        hudPaint.color = 0xFF666677.toInt()
        hudPaint.textSize = 18f
        canvas.drawText("$biomeLabel | Depth: ${depth.toInt()}m", 16f, hudTop + barHeight + 78f, hudPaint)
    }

    fun restart() {
        depth = 0f
        playerCol = COLUMN_COUNT / 2f
        heat = 0f
        oxygen = MAX_OXYGEN
        integrity = 100f
        score = 0
        gameOver = false
        gameOverReason = ""
        currentBiome = Biome.STONE
        particles.clear()
        collectibles.clear()
        lastCollectibleSpawn = 0f
        civilizationFound = false
        civilizationDepth = 0
        fossilsFound = 0
        tapLeft = false
        tapRight = false
        driftVelocity = 0f
        gravityFlipped = false
        gravityFlipTimer = 0f
        shakeAmount = 0f
        messageText = ""
        messageTimer = 0
        drillGlow = 0f
        screenColumns = Array(COLUMN_COUNT) { ColumnData().apply {
            offset = 0f; nextRock = 0f; rockWidth = 3f + random.nextFloat() * 3f
        }}
        scoreCallback(0)
        invalidate()
    }
}

class ColumnData(var offset: Float = 0f, var lastOffset: Float = 0f, var nextRock: Float = 0f, var rockWidth: Float = 0f)

enum class CollectibleType { MINERAL, FOSSIL, CRYSTAL, REPAIR }

data class Collectible(val col: Float, val depth: Float, val type: CollectibleType)

data class DigParticle(var x: Float, var y: Float, var vx: Float, var vy: Float, var color: Int, var life: Float)
