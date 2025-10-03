package com.example.foodordering.Fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodordering.PayOutActivity
import com.example.foodordering.adaptar.CartAdapter
import com.example.foodordering.databinding.FragmentCartBinding
import com.example.foodordering.model.CartItems
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class CartFragment : Fragment() {
    private lateinit var binding: FragmentCartBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var cartAdapter: CartAdapter
    private lateinit var userId: String

    private val foodNames = mutableListOf<String>()
    private val foodPrices = mutableListOf<String>()
    private val foodDescriptions = mutableListOf<String>()
    private val foodImagesUri = mutableListOf<String>()
    private val foodIngredients = mutableListOf<String>()
    private val quantity = mutableListOf<Int>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentCartBinding.inflate(inflater, container, false)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        userId = auth.currentUser?.uid ?: ""

        return binding.root
    }

    override fun onResume() {
        super.onResume()
        retrieveCartItems()

        // Ensure button is set every time fragment is visible
        binding.proceedButton.setOnClickListener {
            if (foodNames.isEmpty()) {
                Toast.makeText(requireContext(), "Cart is empty", Toast.LENGTH_SHORT).show()
            } else {
                getOrderItemsDetails()
            }
        }
    }
    private val cartItemKeys = mutableListOf<String>()// add item key

    private fun retrieveCartItems() {
        val foodReference: DatabaseReference = database.reference.child("user").child(userId).child("CartItems")

        foodReference.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                foodNames.clear()
                foodPrices.clear()
                foodDescriptions.clear()
                foodImagesUri.clear()
                foodIngredients.clear()
                quantity.clear()
                cartItemKeys.clear() // Clear keys before adding new ones

                for (foodSnapshot in snapshot.children) {
                    val cartItems = foodSnapshot.getValue(CartItems::class.java)
                    cartItems?.let {
                        foodNames.add(it.foodName ?: "")
                        foodPrices.add(it.foodPrice ?: "")
                        foodDescriptions.add(it.foodDescription ?: "")
                        foodImagesUri.add(it.foodImage ?: "")
                        foodIngredients.add(it.foodIngredient ?: "")
                        quantity.add(it.foodQuantity ?: 1)
                        cartItemKeys.add(foodSnapshot.key!!)// Store the Firebase key
                    }
                }

                // Ensure UI updates after loading items
                setAdapter()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Failed to fetch data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setAdapter() {
        activity?.runOnUiThread {
            cartAdapter = CartAdapter(requireContext(), foodNames, foodPrices, foodDescriptions, foodImagesUri, quantity, foodIngredients,cartItemKeys)
            binding.cartRecyclerView.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
            binding.cartRecyclerView.adapter = cartAdapter
        }
    }

    private fun getOrderItemsDetails() {
        val orderIdReference = database.reference.child("user").child(userId).child("CartItems")

        val foodQuantities = cartAdapter.getUpdatedItemsQuantities()
        val foodName = mutableListOf<String>()
        val foodPrice = mutableListOf<String>()
        val foodImage = mutableListOf<String>()
        val foodDescription = mutableListOf<String>()
        val foodIngredient = mutableListOf<String>()

        orderIdReference.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (foodSnapshot in snapshot.children) {
                    val orderItems = foodSnapshot.getValue(CartItems::class.java)
                    orderItems?.let {
                        foodName.add(it.foodName ?: "")
                        foodPrice.add(it.foodPrice ?: "")
                        foodDescription.add(it.foodDescription ?: "")
                        foodImage.add(it.foodImage ?: "")
                        foodIngredient.add(it.foodIngredient ?: "")
                    }
                }

                // Only proceed if we have items
                if (foodName.isNotEmpty()) {
                    orderNow(foodName, foodPrice, foodDescription, foodImage, foodIngredient, foodQuantities)
                } else {
                    Toast.makeText(requireContext(), "No items in cart", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Order failed. Try again.", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun orderNow(foodName: MutableList<String>, foodPrice: MutableList<String>, foodDescription: MutableList<String>, foodImage: MutableList<String>, foodIngredient: MutableList<String>, foodQuantities: MutableList<Int>) {
        val intent = Intent(requireContext(), PayOutActivity::class.java)
        intent.putExtra("FoodItemName", ArrayList(foodName))
        intent.putExtra("FoodItemPrice", ArrayList(foodPrice))
        intent.putExtra("FoodItemImage", ArrayList(foodImage))
        intent.putExtra("FoodItemDescription", ArrayList(foodDescription))
        intent.putExtra("FoodItemIngredient", ArrayList(foodIngredient))
        intent.putExtra("FoodItemQuantities", ArrayList(foodQuantities))
        startActivity(intent)
    }
}
