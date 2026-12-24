package com.example.data

object DefaultCatalogs {

    data class SeedTask(
        val id: String,
        val name: String,
        val category: TaskCategory,
        val iconName: String,
        val pointsPerHour: Double,
        val neutral: Boolean = false,
    )

    data class SeedFavor(
        val id: String,
        val name: String,
        val category: FavorCategory,
        val pointsCost: Double,
        val iconName: String,
    )

    data class SeedKidTask(
        val id: String,
        val name: String,
        val starsReward: Int,
        val iconName: String,
    )

    val defaultTasks = listOf(
        // Cocina
        SeedTask("seed_cocinar", "Cocinar", TaskCategory.COCINA, "restaurant", 1.5),
        SeedTask("seed_limpiar_cocina", "Limpiar la cocina", TaskCategory.COCINA, "cleaning", 2.0),
        SeedTask("seed_lavavajillas", "Fregar platos / lavavajillas", TaskCategory.COCINA, "kitchen", 1.2),

        // Limpieza
        SeedTask("seed_banos", "Limpiar baños a fondo", TaskCategory.LIMPIEZA, "bathtub", 2.5),
        SeedTask("seed_aspirar", "Aspirar y fregar suelo", TaskCategory.LIMPIEZA, "home", 1.8),
        SeedTask("seed_polvo", "Quitar polvo y ordenar", TaskCategory.LIMPIEZA, "auto_awesome", 1.3),
        SeedTask("seed_cristales", "Limpiar cristales / ventanas", TaskCategory.LIMPIEZA, "window", 2.0),

        // Ropa
        SeedTask("seed_lavadora", "Poner lavadora y tender", TaskCategory.ROPA, "local_laundry", 1.2),
        SeedTask("seed_doblar_ropa", "Doblar y guardar ropa", TaskCategory.ROPA, "checkroom", 1.3),
        SeedTask("seed_planchar", "Planchar", TaskCategory.ROPA, "iron", 2.0),
        SeedTask("seed_sabanas", "Cambiar sábanas y toallas", TaskCategory.ROPA, "bed", 1.5),

        // Compras y Gestión
        SeedTask("seed_compra", "Hacer la compra", TaskCategory.COMPRAS_GESTION, "shopping_cart", 1.5),
        SeedTask("seed_basura", "Bajar basura y reciclaje", TaskCategory.COMPRAS_GESTION, "delete", 1.0),
        SeedTask("seed_tramites", "Trámites y facturas", TaskCategory.COMPRAS_GESTION, "receipt", 1.6),

        // Carga Mental
        SeedTask("seed_menu", "Planificar menús semanales", TaskCategory.CARGA_MENTAL, "psychology", 1.5),
        SeedTask("seed_citas", "Pedir citas médicas / colegio", TaskCategory.CARGA_MENTAL, "calendar", 1.6),
        SeedTask("seed_organizar", "Coordinar agendas y recados", TaskCategory.CARGA_MENTAL, "checklist", 1.4),

        // Cuidado Familiar
        SeedTask("seed_colegio", "Llevar / recoger peques", TaskCategory.CUIDADO_FAMILIAR, "directions_walk", 1.5),
        SeedTask("seed_deberes", "Deberes y baño infantil", TaskCategory.CUIDADO_FAMILIAR, "family", 2.0),

        // Hogar y Mascotas
        SeedTask("seed_mascota", "Pasear / cuidar mascota", TaskCategory.HOGAR_MASCOTAS, "pets", 1.0),
        SeedTask("seed_bricolaje", "Reparaciones y bricolaje", TaskCategory.HOGAR_MASCOTAS, "build", 2.2),
        SeedTask("seed_plantas", "Cuidar plantas y terraza", TaskCategory.HOGAR_MASCOTAS, "eco", 1.0),

        // Neutras / Autocuidado (0 pts/h, no alteran ranking de carga)
        SeedTask("seed_deporte", "Deporte / gimnasio", TaskCategory.NEUTRA_AUTOCUIDADO, "fitness", 0.0, neutral = true),
        SeedTask("seed_fisio", "Fisioterapeuta", TaskCategory.NEUTRA_AUTOCUIDADO, "healing", 0.0, neutral = true),
        SeedTask("seed_psicologo", "Psicólogo / terapia", TaskCategory.NEUTRA_AUTOCUIDADO, "self_improvement", 0.0, neutral = true),
        SeedTask("seed_medico", "Médico / revisión", TaskCategory.NEUTRA_AUTOCUIDADO, "medical", 0.0, neutral = true),
        SeedTask("seed_hobby", "Tiempo personal / hobby", TaskCategory.NEUTRA_AUTOCUIDADO, "book", 0.0, neutral = true),
    )

    val defaultFavors = listOf(
        SeedFavor("fav_manana_libre", "Mañana libre", FavorCategory.TIEMPO_LIBRE, 4.0, "wb_sunny"),
        SeedFavor("fav_tarde_libre", "Tarde libre", FavorCategory.TIEMPO_LIBRE, 4.0, "coffee"),
        SeedFavor("fav_dia_libre", "Día libre completo", FavorCategory.TIEMPO_LIBRE, 8.0, "beach_access"),
        SeedFavor("fav_finde_libre", "Fin de semana libre", FavorCategory.TIEMPO_LIBRE, 18.0, "weekend"),
        SeedFavor("fav_semana_libre", "Semana libre", FavorCategory.TIEMPO_LIBRE, 45.0, "flight"),
        SeedFavor("fav_masaje", "Masaje relajante (30 min)", FavorCategory.CUIDADO_EXTRA, 3.0, "spa"),
        SeedFavor("fav_restaurante", "Invitación a restaurante", FavorCategory.CUIDADO_EXTRA, 10.0, "restaurant"),
        SeedFavor("fav_desayuno", "Desayuno en la cama", FavorCategory.CUIDADO_EXTRA, 2.5, "bakery"),
        SeedFavor("fav_peli", "Elegir película y plan", FavorCategory.CUIDADO_EXTRA, 2.0, "movie"),
    )

    val defaultKidTasks = listOf(
        SeedKidTask("kid_juguetes", "Recoger juguetes", 2, "toys"),
        SeedKidTask("kid_cama", "Hacer la cama", 1, "bed"),
        SeedKidTask("kid_mesa", "Poner o quitar la mesa", 2, "restaurant"),
        SeedKidTask("kid_ropa", "Llevar ropa sucia al cesto", 1, "checkroom"),
        SeedKidTask("kid_mochila", "Preparar mochila del cole", 2, "school"),
        SeedKidTask("kid_dientes", "Lavarse los dientes", 1, "sparkles"),
        SeedKidTask("kid_mascota", "Ayudar con la mascota", 2, "pets"),
        SeedKidTask("kid_plantas", "Regar las plantas", 1, "eco"),
    )
}
