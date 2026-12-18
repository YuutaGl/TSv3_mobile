package com.tsv3.mobile.ui.main

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.data.config.ThemeStore
import com.tsv3.mobile.data.network.ApiException
import com.tsv3.mobile.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private var avatarData = ""

    private val pickImage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        val data = encodeImage(uri) ?: return@registerForActivityResult
        avatarData = data
        (requireActivity().application as App).themeStore.avatar = data
        binding.avatar.setImageBitmap(decodeImage(data))
        viewLifecycleOwner.lifecycleScope.launch { post("avatar", mapOf("avatar" to data), "Аватара обновлена") }
    }

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        FragmentProfileBinding.inflate(inflater, c, false).root.also { _binding = FragmentProfileBinding.bind(it) }

    override fun onViewCreated(view: View, state: Bundle?) {
        val app = requireActivity().application as App
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { app.tickets.profile() }
                .onSuccess { p ->
                    binding.username.text = "@${p.username}"
                    binding.displayName.setText(p.displayName)
                    if (p.avatar.isNotBlank()) {
                        avatarData = p.avatar
                        decodeImage(p.avatar)?.let { binding.avatar.setImageBitmap(it) }
                    } else if (app.themeStore.avatar.isNotBlank()) {
                        avatarData = app.themeStore.avatar
                        decodeImage(avatarData)?.let { binding.avatar.setImageBitmap(it) }
                    }
                }
                .onFailure { binding.status.text = it.message ?: getString(R.string.error_generic) }
        }
        binding.pickAvatar.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            pickImage.launch(Intent.createChooser(intent, getString(R.string.change_avatar)))
        }
        binding.saveName.setOnClickListener {
            val name = binding.displayName.text.toString().trim()
            if (name.isEmpty()) { binding.status.text = "Имя не может быть пустым"; return@setOnClickListener }
            viewLifecycleOwner.lifecycleScope.launch { post("name", mapOf("display_name" to name), "Имя обновлено") }
        }
        binding.savePassword.setOnClickListener {
            val cur = binding.currentPassword.text.toString()
            val new = binding.newPassword.text.toString()
            val confirm = binding.confirmPassword.text.toString()
            if (new.length < 8) { binding.status.text = "Новый пароль — минимум 8 символов"; return@setOnClickListener }
            if (new != confirm) { binding.status.text = "Пароли не совпадают"; return@setOnClickListener }
            viewLifecycleOwner.lifecycleScope.launch {
                post("password", mapOf("current_password" to cur, "new_password" to new,
                    "confirm_password" to confirm), "Пароль изменён")
                binding.currentPassword.text?.clear()
                binding.newPassword.text?.clear()
                binding.confirmPassword.text?.clear()
            }
        }
        val themes = mapOf(R.id.themeDark to ThemeStore.THEME_DARK,
            R.id.themeLight to ThemeStore.THEME_LIGHT, R.id.themeMidnight to ThemeStore.THEME_MIDNIGHT)
        (themes.entries.firstOrNull { it.value == app.themeStore.theme }?.key)?.let {
            binding.themeGroup.check(it)
        }
        binding.themeGroup.setOnCheckedChangeListener { _, id ->
            val t = themes[id] ?: return@setOnCheckedChangeListener
            app.themeStore.theme = t
            app.applyTheme()
            requireActivity().recreate()
        }
    }

    private suspend fun post(action: String, payload: Map<String, String>, success: String) {
        try {
            (requireActivity().application as App).tickets.updateProfile(action, payload)
            binding.status.text = success
            Toast.makeText(requireContext(), success, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            binding.status.text = (e as? ApiException)?.message ?: e.message ?: getString(R.string.error_generic)
        }
    }

    private fun encodeImage(uri: Uri): String? {
        val raw = requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
        val scaled = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun decodeImage(data: String): Bitmap? = runCatching {
        val raw = Base64.decode(data.substringAfter(","), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(raw, 0, raw.size)
    }.getOrNull()

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
