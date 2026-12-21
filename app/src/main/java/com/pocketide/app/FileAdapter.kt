package com.pocketide.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pocketide.app.databinding.ItemFileBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileAdapter(
    private var items: List<File>,
    private val onClick: (File) -> Unit,
    private val onLongClick: (File) -> Unit
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    inner class FileViewHolder(val binding: ItemFileBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val binding = ItemFileBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FileViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val file = items[position]
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        holder.binding.tvName.text = file.name
        holder.binding.tvMeta.text = if (file.isDirectory) {
            val count = file.listFiles()?.size ?: 0
            "Folder • $count items"
        } else {
            "${file.length()} bytes • ${sdf.format(Date(file.lastModified()))}"
        }
        holder.binding.ivIcon.setImageResource(
            if (file.isDirectory) android.R.drawable.ic_menu_agenda
            else android.R.drawable.ic_menu_edit
        )
        holder.binding.root.setOnClickListener { onClick(file) }
        holder.binding.root.setOnLongClickListener {
            onLongClick(file)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<File>) {
        items = newItems
        notifyDataSetChanged()
    }
}
