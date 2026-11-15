package com.thesis.fursight.feature.chatbot.domain.model

enum class ChatFeedback {
    POSITIVE,
    NEGATIVE
}

/** Why a reply was not helpful. Codes are stored; labels are what the owner taps. */
enum class FeedbackReason(val label: String) {
    INACCURATE("Not accurate"),
    NOT_ABOUT_MY_PET("Not about my pet"),
    TOO_LONG("Too long"),
    NOT_HELPFUL("Not helpful")
}
