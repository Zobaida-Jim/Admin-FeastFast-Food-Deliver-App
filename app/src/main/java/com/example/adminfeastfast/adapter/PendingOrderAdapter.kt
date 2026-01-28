package com.example.adminfeastfast.adapter
import android.net.Uri
import android.content.Context
import android.view.LayoutInflater

import androidx.compose.ui.semantics.error

import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.adminfeastfast.databinding.PendingOrdersItemBinding
import com.example.adminfeastfast.model.OrderDetails

class PendingOrderAdapter(
    private val context: Context,
    private val customerNames: MutableList<String>,
    private val totalPrice: MutableList<String>,
    private val foodImages: MutableList<String>,
    private val orderList: MutableList<OrderDetails>,
    private val listener: OnItemClicked
) : RecyclerView.Adapter<PendingOrderAdapter.ViewHolder>() {

    interface OnItemClicked {
        fun onItemClickListener(position: Int)
        fun onItemAcceptClickListener(position: Int)
        fun onItemDispatchClickListener(position: Int)
        // New method for payment
        fun onItemPaymentReceivedClickListener(position: Int)
    }

    // Tracks the "Accept" vs "Dispatch" state for each item
    private val acceptedState = MutableList(customerNames.size) { false }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = PendingOrdersItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = customerNames.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(position)
    }

    inner class ViewHolder(private val binding: PendingOrdersItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int) {
            // Bind Data
            binding.customerName.text = customerNames[position]
            binding.pendingOrderQuantity.text = totalPrice[position] // Displaying Price/Quantity

            // Load Image with Glide
            try {
                val imageUrl = foodImages[position]
                Glide.with(context)
                    .load(Uri.parse(imageUrl))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.stat_notify_error)
                    .into(binding.orderImage)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Item Click Listener (Open Details)
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onItemClickListener(pos)
                }
            }

            // --- Handle Payment Button State ---
            // Check if payment is already true in the model
            val isPaymentReceived = orderList[position].paymentReceived

            if (isPaymentReceived) {
                binding.paymentReceived.text = "Paid"
                binding.paymentReceived.isEnabled = false // Disable button so they can't click again
                // Optional: Change button color to gray or keep it green to show success
                binding.paymentReceived.alpha = 0.5f
            } else {
                binding.paymentReceived.text = "Payment" // Or whatever your default text is
                binding.paymentReceived.isEnabled = true
                binding.paymentReceived.alpha = 1.0f
            }

            // --- Handle Accept/Dispatch Button State ---
            val isAccepted = acceptedState[position]
            if (!isAccepted) {
                binding.orderAcceptButton.text = "Accept"
            } else {
                binding.orderAcceptButton.text = "Dispatch"
            }

            // --- Click Listeners ---

            // 1. Payment Received Button
            binding.paymentReceived.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    // Update local model immediately
                    orderList[pos].paymentReceived = true

                    // Update UI immediately (change text to Paid)
                    binding.paymentReceived.text = "Paid"
                    binding.paymentReceived.isEnabled = false
                    binding.paymentReceived.alpha = 0.5f

                    // Notify Activity to update Database
                    listener.onItemPaymentReceivedClickListener(pos)

                    Toast.makeText(context, "Payment Marked Received", Toast.LENGTH_SHORT).show()
                }
            }

            // 2. Accept / Dispatch Button
            binding.orderAcceptButton.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener

                if (!acceptedState[pos]) {
                    // ACTION: ACCEPT
                    acceptedState[pos] = true
                    binding.orderAcceptButton.text = "Dispatch"
                    Toast.makeText(context, "Order Accepted", Toast.LENGTH_SHORT).show()
                    listener.onItemAcceptClickListener(pos)
                } else {
                    // ACTION: DISPATCH (Remove Item)

                    // 1. Notify the Activity to update Database
                    listener.onItemDispatchClickListener(pos)

                    // 2. Remove from ALL local lists to keep indices synced
                    customerNames.removeAt(pos)
                    totalPrice.removeAt(pos)
                    foodImages.removeAt(pos)
                    orderList.removeAt(pos)
                    acceptedState.removeAt(pos)

                    // 3. Notify Adapter to animate removal
                    notifyItemRemoved(pos)
                    notifyItemRangeChanged(pos, customerNames.size)

                    Toast.makeText(context, "Order Dispatched", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
