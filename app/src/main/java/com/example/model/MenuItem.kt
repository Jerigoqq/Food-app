package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class MenuCategory(val label: String) {
    ALL("All (10)"),
    NOODLES_RICE("Noodles & Rice"),
    INDIAN_SPECIALS("Indian Specials"),
    ROLLS_BURGERS("Rolls & Burgers"),
    SNACKS_STARTERS("Starters & Sides")
}

data class MenuItem(
    val id: String,
    val name: String,
    val description: String,
    val category: MenuCategory,
    val priceInr: Int = FIXED_PRICE_INR,
    val prepMinutes: Int,
    val spiceLabel: String,
    @DrawableRes val imageRes: Int
) {
    companion object {
        const val FIXED_PRICE_INR = 99
    }
}

data class CartItem(
    val menuItem: MenuItem,
    val quantity: Int
) {
    val lineTotalInr: Int get() = menuItem.priceInr * quantity
}

object MenuCatalog {
    val items: List<MenuItem> = listOf(
        MenuItem(
            id = "veg_hakka_noodles",
            name = "Veg Hakka Noodles",
            description = "Wok-tossed noodles with crisp bell peppers, shredded cabbage, carrots & spring onions.",
            category = MenuCategory.NOODLES_RICE,
            prepMinutes = 15,
            spiceLabel = "Medium Spice",
            imageRes = R.drawable.img_hakka_noodles_1795954855067
        ),
        MenuItem(
            id = "veg_fried_rice",
            name = "Veg Fried Rice",
            description = "Aromatic long-grain rice stir-fried with sweet corn, peas, carrots & soy-garlic seasoning.",
            category = MenuCategory.NOODLES_RICE,
            prepMinutes = 15,
            spiceLabel = "Mild Spice",
            imageRes = R.drawable.img_fried_rice_1795954875397
        ),
        MenuItem(
            id = "veg_manchurian",
            name = "Veg Manchurian",
            description = "Crispy vegetable dumplings simmered in a rich, glossy ginger-garlic Manchurian gravy.",
            category = MenuCategory.SNACKS_STARTERS,
            prepMinutes = 18,
            spiceLabel = "Tangy & Spicy",
            imageRes = R.drawable.img_manchurian_1795954875856
        ),
        MenuItem(
            id = "masala_dosa",
            name = "Masala Dosa",
            description = "Golden crispy crepe filled with spiced potato masala, served with coconut chutney & sambar.",
            category = MenuCategory.INDIAN_SPECIALS,
            prepMinutes = 15,
            spiceLabel = "Classic Mild",
            imageRes = R.drawable.img_masala_dosa_1795954855437
        ),
        MenuItem(
            id = "paneer_roll",
            name = "Paneer Roll",
            description = "Smoky spiced paneer cubes, crunchy onions & fresh mint chutney wrapped in flaky paratha.",
            category = MenuCategory.ROLLS_BURGERS,
            prepMinutes = 12,
            spiceLabel = "Medium Spice",
            imageRes = R.drawable.img_paneer_roll_1795954855870
        ),
        MenuItem(
            id = "veg_chowmein",
            name = "Veg Chowmein",
            description = "Desi street-style stir-fried noodles tossed with capsicum, soy sauce & toasted sesame.",
            category = MenuCategory.NOODLES_RICE,
            prepMinutes = 14,
            spiceLabel = "Street Spicy",
            imageRes = R.drawable.img_chowmein_1795954875911
        ),
        MenuItem(
            id = "aloo_paratha",
            name = "Aloo Paratha",
            description = "Hearty whole-wheat paratha stuffed with spiced mashed potatoes, served with curd & pickle.",
            category = MenuCategory.INDIAN_SPECIALS,
            prepMinutes = 14,
            spiceLabel = "Homestyle",
            imageRes = R.drawable.img_aloo_paratha_1795954876274
        ),
        MenuItem(
            id = "cheese_sandwich",
            name = "Cheese Sandwich",
            description = "Triple-layered Bombay grilled sandwich loaded with melted cheese, veggies & green chutney.",
            category = MenuCategory.ROLLS_BURGERS,
            prepMinutes = 10,
            spiceLabel = "Cheesy Mild",
            imageRes = R.drawable.img_cheese_sandwich_1795954876327
        ),
        MenuItem(
            id = "chilli_potato",
            name = "Chilli Potato",
            description = "Crunchy golden potato fingers glazed in spicy-sweet chilli sauce & toasted sesame seeds.",
            category = MenuCategory.SNACKS_STARTERS,
            prepMinutes = 15,
            spiceLabel = "Hot & Sweet",
            imageRes = R.drawable.img_chilli_potato_1795954877004
        ),
        MenuItem(
            id = "veg_burger",
            name = "Veg Burger",
            description = "Crispy herb-spiced veg patty with melted cheddar, crisp lettuce, tomato & signature mayo.",
            category = MenuCategory.ROLLS_BURGERS,
            prepMinutes = 12,
            spiceLabel = "Classic Savory",
            imageRes = R.drawable.img_veg_burger_1795954927767
        )
    )
}
