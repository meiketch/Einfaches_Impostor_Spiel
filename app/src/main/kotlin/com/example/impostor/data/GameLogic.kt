package com.example.impostor.data

import kotlin.random.Random

class GameLogic(private val repository: GameRepository? = null) {
    
    fun selectGameWord(): GameWord {
        var words = repository?.getWordList() ?: WordList.words
        
        val selectedCategory = repository?.getLastSelectedCategory() ?: "Zufällig"
        val isRandom = repository?.getCategoryRandom() ?: true
        
        if (!isRandom && selectedCategory != "Zufällig") {
            val filtered = words.filter { it.category == selectedCategory }
            if (filtered.isNotEmpty()) {
                words = filtered
            }
        }
        
        val random = Random(System.nanoTime())
        return words[random.nextInt(words.size)]
    }
    
    fun createGameRound(
        players: List<Player>,
        impostorCount: Int,
        jesterMaxCount: Int,
        detectiveMaxCount: Int,
        itemsPerDetective: Int,
        doppelgangerMaxCount: Int
    ): GameRound {
        val random = Random(System.nanoTime())
        
        // Probability check helper for individual slots
        fun calculateActualCount(role: String, maxCount: Int): Int {
            if (repository == null || maxCount <= 0) return maxCount
            
            val prob = if (repository.getRoleRandom(role)) {
                random.nextInt(20, 81) // 20% to 80%
            } else {
                repository.getRoleProbability(role)
            }
            
            var count = 0
            for (i in 1..maxCount) {
                if (random.nextInt(100) < prob) {
                    count++
                }
            }
            return count
        }

        // Determine actual counts based on individual probability checks
        val actualJesterCount = calculateActualCount("jester", jesterMaxCount)
        val actualDetectiveCount = calculateActualCount("detective", detectiveMaxCount)
        val actualDoppelCount = calculateActualCount("doppelganger", doppelgangerMaxCount)
        
        require(players.size >= (impostorCount + actualJesterCount + actualDetectiveCount + actualDoppelCount + 1)) { 
            "Nicht genügend Spieler für diese Rollenverteilung" 
        }
        
        val word = selectGameWord()
        val shuffledPlayers = players.shuffled(random)
        
        val impostors = shuffledPlayers.take(impostorCount).map { it.id }
        val jesters = shuffledPlayers.drop(impostorCount).take(actualJesterCount).map { it.id }
        val detectives = shuffledPlayers.drop(impostorCount + actualJesterCount).take(actualDetectiveCount).map { it.id }
        val doppelgangers = shuffledPlayers.drop(impostorCount + actualJesterCount + actualDetectiveCount).take(actualDoppelCount).map { it.id }
        
        val allDetectiveItems = repository?.getDetectiveItems() ?: DefaultData.items
        val availableItems = allDetectiveItems.filter { it.minPlayers <= players.size }
        
        val detectiveItemsMap = detectives.associateWith {
            availableItems.shuffled(random).take(itemsPerDetective).map { it.name }
        }
        
        return GameRound(
            id = System.currentTimeMillis().toString(),
            word = word.word,
            clues = word.clues,
            impostors = impostors,
            jesters = jesters,
            detectives = detectives,
            doppelgangers = doppelgangers,
            detectiveItemsMap = detectiveItemsMap,
            timestamp = System.currentTimeMillis()
        )
    }
}
