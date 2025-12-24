package ru.netology.nmedia.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.model.FeedModel
import ru.netology.nmedia.repository.PostRepository
import ru.netology.nmedia.repository.PostRepositoryImpl
import ru.netology.nmedia.util.SingleLiveEvent
import java.io.IOException

private val empty = Post(
    id = 0,
    content = "",
    author = "",
    likedByMe = false,
    likes = 0,
    published = ""
)

class PostViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PostRepository = PostRepositoryImpl()
    private val _data = MutableLiveData(FeedModel())
    val data: LiveData<FeedModel>
        get() = _data
    val edited = MutableLiveData(empty)
    private val _postCreated = SingleLiveEvent<Unit>()
    val postCreated: LiveData<Unit>
        get() = _postCreated

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _data.value = FeedModel(loading = true)
            try {
                val posts = repository.getAll()
                _data.value = FeedModel(posts = posts, empty = posts.isEmpty())
            } catch (_: IOException) {
                _data.value = FeedModel(error = true)
            }
        }
    }

    fun save() {
        edited.value?.let {
            viewModelScope.launch {
                repository.save(it)
                _postCreated.value = Unit
            }
        }
        edited.value = empty
    }

    fun edit(post: Post) {
        edited.value = post
    }

    fun changeContent(content: String) {
        val text = content.trim()
        if (edited.value?.content == text) {
            return
        }
        edited.value = edited.value?.copy(content = text)
    }

    fun likeById(id: Long) {
        viewModelScope.launch {
            try {
                val likedPost = repository.likeById(id)
                _data.value = _data.value?.copy(posts = _data.value?.posts?.map {
                    if (it.id == id) likedPost else it
                } as List<Post>)
            } catch (_: Exception) {
                _data.value = _data.value?.copy(error = true)
            }
        }
    }

    fun unlikeById(id: Long) {
        viewModelScope.launch {
            try {
                val unlikedPost = repository.unlikeById(id)
                _data.value = _data.value?.copy(
                    posts = _data.value?.posts?.map {
                        if (it.id == id) unlikedPost else it
                    } ?: emptyList()
                )
                _data.value = _data.value?.copy(error = false)

            } catch (e: Exception) {
                Log.e("PostViewModel", "Error unliking post with id $id", e)
                _data.value = _data.value?.copy(error = true)
            }
        }
    }

    fun removeById(id: Long) {
        viewModelScope.launch {
            val oldPosts = _data.value?.posts.orEmpty()

            try {
                repository.removeById(id)

                _data.value = _data.value?.copy(posts = oldPosts.filter { it.id != id })

            } catch (_: IOException) {

                _data.value = _data.value?.copy(posts = oldPosts)
            }
        }
    }
}
