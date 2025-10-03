package com.example.foodordering

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.foodordering.databinding.ActivityPayOutBinding
import com.example.foodordering.model.OrderDetails
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class PayOutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPayOutBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var name: String
    private lateinit var address: String
    private lateinit var phone: String
    private lateinit var databaseReference: DatabaseReference
    private lateinit var userId: String

    private var foodItemName = arrayListOf<String>()
    private var foodItemPrice = arrayListOf<String>()
    private var foodItemImage = arrayListOf<String>()
    private var foodItemDescription = arrayListOf<String>()
    private var foodItemIngredient = arrayListOf<String>()
    private var foodItemQuantities = arrayListOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPayOutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        databaseReference = FirebaseDatabase.getInstance().reference

        // Set user data
        setUserData()

        // Get intent data safely
        getIntentData()

        // Calculate and set total amount
        val totalAmount = calculateTotalAmount()
        binding.totalAmount.setText("$totalAmount Rs")

        // Handle back button
        binding.backButton.setOnClickListener { finish() }

        // Handle order button
        binding.PlaceMyOrder.setOnClickListener {
            // get data from textView
            name = binding.name.text.toString().trim()
            address = binding.address.text.toString().trim()
            phone = binding.phone.text.toString().trim()
            if (name.isBlank()&&address.isBlank()&&phone.isBlank()){
                Toast.makeText(this, "Please Enter all the details ", Toast.LENGTH_SHORT).show()
            }else{
                placeOrder()
            }

        }
    }

    private fun placeOrder() {
        userId = auth.currentUser?.uid?:""
        val time = System.currentTimeMillis()
        val itemPushKey = databaseReference.child("OrderDetails").push().key
        val totalAmount = foodItemPrice.zip(foodItemQuantities) { price, quantity ->
            price.toDouble() * quantity
        }.sum().toString()
        val orderDetails = OrderDetails(
            userId,
            name,
            foodItemName,
            foodItemPrice,
            foodItemImage,
            foodItemQuantities,
            address,
            totalAmount,
            phone,
            time,
            itemPushKey,
            false,
            false
        )

        val orderReference = databaseReference.child("OrderDetails").child(itemPushKey!!)
        orderReference.setValue(orderDetails).addOnSuccessListener {
            val bottomSheetDialog = CongratsBottomSheet()
            bottomSheetDialog.show(supportFragmentManager, "Test")
            removeItemFromCart()
            addOrderToHistory(orderDetails)
        }
            .addOnFailureListener {
                Toast.makeText(this, "failed to order", Toast.LENGTH_SHORT).show()
            }
    }

    private fun addOrderToHistory(orderDetails: OrderDetails) {
        databaseReference.child("user").child(userId).child("BuyHistory")
            .child(orderDetails.itemPushKey!!)
            .setValue(orderDetails).addOnSuccessListener {

            }
    }

    private fun removeItemFromCart() {
        val cartItemReference = databaseReference.child("user").child(userId).child("CartItems")
        cartItemReference.removeValue()
    }

    private fun getIntentData() {
        val intent = intent
        foodItemName = intent.getStringArrayListExtra("FoodItemName") ?: arrayListOf()
        foodItemPrice = intent.getStringArrayListExtra("FoodItemPrice") ?: arrayListOf()
        foodItemImage = intent.getStringArrayListExtra("FoodItemImage") ?: arrayListOf()
        foodItemDescription = intent.getStringArrayListExtra("FoodItemDescription") ?: arrayListOf()
        foodItemIngredient = intent.getStringArrayListExtra("FoodItemIngredient") ?: arrayListOf()
        foodItemQuantities = intent.getIntegerArrayListExtra("FoodItemQuantities") ?: arrayListOf()

        if (foodItemName.isEmpty() || foodItemPrice.isEmpty()) {
            Log.e("PayOutActivity", "Error: Food items data is missing")
        }
    }

    private fun calculateTotalAmount(): Int {
        var totalAmount = 0

        for (i in foodItemPrice.indices) {
            val price = foodItemPrice[i]

            // Extract integer price safely
            val priceIntValue = price.filter { it.isDigit() }.toIntOrNull() ?: 0
            val quantity = foodItemQuantities.getOrNull(i) ?: 1

            totalAmount += priceIntValue * quantity
        }

        return totalAmount
    }

    private fun setUserData() {
        val user = auth.currentUser
        if (user != null) {
            val userId = user.uid
            val userReference = databaseReference.child("user").child(userId)

            userReference.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val names = snapshot.child("name").getValue(String::class.java) ?: ""
                        val addresses = snapshot.child("address").getValue(String::class.java) ?: ""
                        val phones = snapshot.child("phone").getValue(String::class.java) ?: ""

                        binding.apply {
                            name.setText(names)   // Assuming userName exists in XML
                            address.setText(addresses)
                            phone.setText(phones)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("PayOutActivity", "Failed to retrieve user data", error.toException())
                }
            })
        }
    }
}
