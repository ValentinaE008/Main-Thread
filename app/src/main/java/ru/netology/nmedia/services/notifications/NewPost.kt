package ru.netology.nmedia.services.notifications

data class NewPost(
    val postId: Long,
    val postAuthor: String,
    val postContent: String
)