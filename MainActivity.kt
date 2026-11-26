package com.noir.player

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class Track(val id: Long, val title: String, val artist: String, val uri: Uri)

class MainActivity : Activity() {
    private val tracks = mutableListOf<Track>()
    private var player: ExoPlayer? = null
    private lateinit var list: LinearLayout
    private lateinit var nowPlaying: TextView
    private lateinit var miniPlayer: LinearLayout

    private val permission: String
        get() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        buildScreen()
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            loadTracks()
        } else {
            requestPermissions(arrayOf(permission), 100)
        }
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 16)
            setBackgroundColor(Color.rgb(12, 12, 14))
        }
        val brand = TextView(this).apply {
            text = "NOIR"
            textSize = 28f
            setTextColor(Color.rgb(218, 183, 112))
            letterSpacing = 0.22f
        }
        val subtitle = TextView(this).apply {
            text = "YOUR MUSIC, YOUR SPACE"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            letterSpacing = 0.16f
            setPadding(0, 4, 0, 24)
        }
        nowPlaying = TextView(this).apply {
            text = "Choose a song to begin"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 12, 0, 12)
        }
        val heading = TextView(this).apply {
            text = "YOUR LIBRARY"
            textSize = 13f
            setTextColor(Color.rgb(218, 183, 112))
            setPadding(0, 12, 0, 12)
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = android.widget.ScrollView(this).apply { addView(list) }
        miniPlayer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 10, 12, 10)
            setBackgroundColor(Color.rgb(31, 29, 27))
            visibility = View.GONE
        }
        val playPause = Button(this).apply {
            text = "Play / Pause"
            setOnClickListener {
                player?.let { if (it.isPlaying) it.pause() else it.play() }
            }
        }
        miniPlayer.addView(nowPlaying, LinearLayout.LayoutParams(0, -2, 1f))
        miniPlayer.addView(playPause)
        page.addView(brand)
        page.addView(subtitle)
        page.addView(heading)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(miniPlayer)
        setContentView(page)
    }

    private fun loadTracks() {
        tracks.clear()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val cursor: Cursor? = contentResolver.query(collection, projection, selection, null, sort)
        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val title = it.getString(titleCol) ?: "Unknown title"
                val artist = it.getString(artistCol) ?: "Unknown artist"
                val uri = ContentUris.withAppendedId(collection, id)
                tracks.add(Track(id, title, artist, uri))
            }
        }
        renderTracks()
    }

    private fun renderTracks() {
        list.removeAllViews()
        if (tracks.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "No music found on this device."
                textSize = 15f
                setTextColor(Color.LTGRAY)
                setPadding(0, 16, 0, 16)
            })
            return
        }
        tracks.forEachIndexed { index, track ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(4, 13, 4, 13)
                setOnClickListener { playTrack(index) }
            }
            row.addView(TextView(this).apply {
                text = track.title
                textSize = 16f
                setTextColor(Color.WHITE)
            })
            row.addView(TextView(this).apply {
                text = track.artist
                textSize = 12f
                setTextColor(Color.LTGRAY)
                setPadding(0, 3, 0, 0)
            })
            list.addView(row)
            val divider = View(this).apply { setBackgroundColor(Color.rgb(48, 46, 43)) }
            list.addView(divider, LinearLayout.LayoutParams(-1, 1))
        }
    }

    private fun playTrack(index: Int) {
        val track = tracks.getOrNull(index) ?: return
        player?.setMediaItem(MediaItem.fromUri(track.uri))
        player?.prepare()
        player?.play()
        nowPlaying.text = "${track.title}  ·  ${track.artist}"
        miniPlayer.visibility = View.VISIBLE
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            loadTracks()
        } else {
            Toast.makeText(this, "NOIR needs audio access to show your music.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
