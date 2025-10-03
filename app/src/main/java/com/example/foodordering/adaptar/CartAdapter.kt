package com.example.foodordering.adaptar

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodordering.databinding.CartItemBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class CartAdapter(
    private val context: Context,
    private val cartItems: MutableList<String>,
    private val cartItemPrices: MutableList<String>,
    private val cartDescriptions: MutableList<String>,
    private val cartImages: MutableList<String>,
    private val cartQuantity: MutableList<Int>,
    private val cartIngredient: MutableList<String>,
    private val cartItemKeys: MutableList<String> // Store Firebase keys
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance()
    private val userId = auth.currentUser?.uid ?: ""
    private val cartItemsReference: DatabaseReference =
        database.reference.child("user").child(userId).child("CartItems")

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = CartItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount(): Int = cartItems.size

    fun getUpdatedItemsQuantities(): MutableList<Int> = ArrayList(cartQuantity)

    inner class CartViewHolder(private val binding: CartItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(position: Int) {
            binding.apply {
                cartFoodName.text = cartItems[position]
                cartItemPrice.text = cartItemPrices[position]

                // Load image using Glide
                val uri = Uri.parse(cartImages[position])
                Glide.with(context).load(uri).into(cartImage)

                cartItemQuantity.text = cartQuantity[position].toString()

                minusbutton.setOnClickListener { decreaseQuantity(position) }
                plusbutton.setOnClickListener { increaseQuantity(position) }
                deleteButton.setOnClickListener { deleteItem(position) }
            }
        }

        private fun increaseQuantity(position: Int) {
            if (cartQuantity[position] < 10) {
                cartQuantity[position]++
                binding.cartItemQuantity.text = cartQuantity[position].toString()
            }
        }

        private fun decreaseQuantity(position: Int) {
            if (cartQuantity[position] > 1) {
                cartQuantity[position]--
                binding.cartItemQuantity.text = cartQuantity[position].toString()
            }
        }

        private fun deleteItem(position: Int) {
            val itemKey = cartItemKeys[position] // Get the correct Firebase key

            cartItemsReference.child(itemKey).removeValue() //change
                .addOnSuccessListener {
                    removeItemFromList(position)
                }
                .addOnFailureListener {
                    Toast.makeText(context, "Failed to delete item", Toast.LENGTH_SHORT).show()
                }
        }

        private fun removeItemFromList(position: Int) {
            cartItems.removeAt(position)
            cartItemPrices.removeAt(position)
            cartDescriptions.removeAt(position)
            cartImages.removeAt(position)
            cartQuantity.removeAt(position)
            cartIngredient.removeAt(position)
            cartItemKeys.removeAt(position) // Remove Firebase key as well

            notifyItemRemoved(position)
            notifyItemRangeChanged(position, cartItems.size)
            Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show()
        }
    }
}
