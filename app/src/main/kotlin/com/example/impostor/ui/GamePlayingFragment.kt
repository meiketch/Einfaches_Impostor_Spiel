package com.example.impostor.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.impostor.data.GameRepository
import com.example.impostor.data.SmsService
import com.example.impostor.databinding.FragmentGamePlayingBinding

class GamePlayingFragment : Fragment() {

    private lateinit var binding: FragmentGamePlayingBinding
    private lateinit var gameRepository: GameRepository
    private lateinit var smsService: SmsService
    private var onGameEnded: (() -> Unit)? = null
    private var onNewRound: (() -> Unit)? = null

    private var pendingDetectiveMessage: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentGamePlayingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        gameRepository = GameRepository(requireContext())
        smsService = SmsService(requireContext())
        
        updateGameInfo()
        
        binding.endGameBtn.setOnClickListener {
            endGame()
        }
        
        binding.newRoundBtn.setOnClickListener {
            newRound()
        }

        binding.sendDetMsgBtn.setOnClickListener {
            prepareDetectiveMessage()
        }

        binding.confirmHandoverBtn.setOnClickListener {
            sendFinalDetectiveMessage()
        }
    }

    private fun updateGameInfo() {
        val currentRound = gameRepository.getCurrentRound()
        val players = gameRepository.getPlayers()
        
        if (currentRound != null) {
            binding.playerCountText.text = players.size.toString()
            binding.impostorCountText.text = currentRound.impostors.size.toString()
        }
    }

    private fun prepareDetectiveMessage() {
        val msg = binding.detectiveMessageInput.text.toString().trim()
        if (msg.isEmpty()) return
        
        pendingDetectiveMessage = msg
        
        // UI umschalten auf Übergabe-Fenster
        binding.mainGameLayout.visibility = View.GONE
        binding.handoverLayout.visibility = View.VISIBLE
    }

    private fun sendFinalDetectiveMessage() {
        val msg = pendingDetectiveMessage ?: return
        val currentRound = gameRepository.getCurrentRound() ?: return
        val players = gameRepository.getPlayers()
        
        val fullMsg = "🕵️ Detektiv Nachricht:\n$msg"
        val dummyMsg = "🕵️ Detektiv Nachricht:\n(Der Detektiv hat eine geheime Nachricht an seine Verbündeten gesendet)"
        
        // Nachricht an alle senden
        for (player in players) {
            val isImpostor = currentRound.impostors.contains(player.id)
            val isDoppelganger = currentRound.doppelgangers.contains(player.id)
            
            if (isImpostor || isDoppelganger) {
                // Dummy Nachricht für Gegner (Impostor & Doppelgänger)
                smsService.sendGlobalInfoMessage(player.phoneNumber, dummyMsg)
            } else {
                // Echte Nachricht für alle anderen (Spieler, Detektive, Jesters)
                smsService.sendGlobalInfoMessage(player.phoneNumber, fullMsg)
            }
        }
        
        // Aufräumen
        pendingDetectiveMessage = null
        binding.detectiveMessageInput.text.clear()
        
        // Zurück zur Hauptansicht
        binding.handoverLayout.visibility = View.GONE
        binding.mainGameLayout.visibility = View.VISIBLE
        
        android.widget.Toast.makeText(requireContext(), "Detektiv-Nachrichten wurden versendet!", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun endGame() {
        val currentRound = gameRepository.getCurrentRound()
        if (currentRound != null) {
            gameRepository.addToGameHistory(currentRound)
        }
        gameRepository.clearCurrentRound()
        onGameEnded?.invoke()
    }

    private fun newRound() {
        val currentRound = gameRepository.getCurrentRound()
        if (currentRound != null) {
            gameRepository.addToGameHistory(currentRound)
        }
        gameRepository.clearCurrentRound()
        onNewRound?.invoke()
    }

    fun setOnGameEndedListener(listener: () -> Unit) {
        this.onGameEnded = listener
    }

    fun setOnNewRoundListener(listener: () -> Unit) {
        this.onNewRound = listener
    }
}
