package com.alexandersv010.asvtools.feature.calc.chemistry

import kotlin.math.abs

/** Familia química para etiquetar la tabla periódica. */
enum class ElementCategory {
    ALKALI,
    ALKALINE,
    TRANSITION,
    POST_TRANSITION,
    METALLOID,
    NONMETAL,
    HALOGEN,
    NOBLE,
    LANTHANIDE,
    ACTINIDE,
}

/** Elemento químico de la tabla periódica offline. */
data class Element(
    val number: Int,
    val symbol: String,
    val name: String,
    val mass: Double,
    val category: ElementCategory,
    val group: Int,
    val period: Int,
)

/** Resultado de una disolución: masa de soluto necesaria. */
data class SolutionResult(
    val molarity: Double,
    val volumeL: Double,
    val molarMass: Double,
    val massG: Double,
)

/** Resultado de una dilución C1·V1 = C2·V2. */
data class DilutionResult(
    val initialMolarity: Double,
    val initialVolumeL: Double,
    val finalMolarity: Double,
    val finalVolumeL: Double,
    val solventToAddL: Double,
)

/** Tabla periódica y cálculos de moles y disoluciones. */
object ChemistryMath {

    val elements: List<Element> = listOf(
        Element(1, "H", "Hidrógeno", 1.008, ElementCategory.NONMETAL, 1, 1),
        Element(2, "He", "Helio", 4.0026, ElementCategory.NOBLE, 18, 1),
        Element(3, "Li", "Litio", 6.94, ElementCategory.ALKALI, 1, 2),
        Element(4, "Be", "Berilio", 9.0122, ElementCategory.ALKALINE, 2, 2),
        Element(5, "B", "Boro", 10.81, ElementCategory.METALLOID, 13, 2),
        Element(6, "C", "Carbono", 12.011, ElementCategory.NONMETAL, 14, 2),
        Element(7, "N", "Nitrógeno", 14.007, ElementCategory.NONMETAL, 15, 2),
        Element(8, "O", "Oxígeno", 15.999, ElementCategory.NONMETAL, 16, 2),
        Element(9, "F", "Flúor", 18.998, ElementCategory.HALOGEN, 17, 2),
        Element(10, "Ne", "Neón", 20.180, ElementCategory.NOBLE, 18, 2),
        Element(11, "Na", "Sodio", 22.990, ElementCategory.ALKALI, 1, 3),
        Element(12, "Mg", "Magnesio", 24.305, ElementCategory.ALKALINE, 2, 3),
        Element(13, "Al", "Aluminio", 26.982, ElementCategory.POST_TRANSITION, 13, 3),
        Element(14, "Si", "Silicio", 28.085, ElementCategory.METALLOID, 14, 3),
        Element(15, "P", "Fósforo", 30.974, ElementCategory.NONMETAL, 15, 3),
        Element(16, "S", "Azufre", 32.06, ElementCategory.NONMETAL, 16, 3),
        Element(17, "Cl", "Cloro", 35.45, ElementCategory.HALOGEN, 17, 3),
        Element(18, "Ar", "Argón", 39.948, ElementCategory.NOBLE, 18, 3),
        Element(19, "K", "Potasio", 39.098, ElementCategory.ALKALI, 1, 4),
        Element(20, "Ca", "Calcio", 40.078, ElementCategory.ALKALINE, 2, 4),
        Element(21, "Sc", "Escandio", 44.956, ElementCategory.TRANSITION, 3, 4),
        Element(22, "Ti", "Titanio", 47.867, ElementCategory.TRANSITION, 4, 4),
        Element(23, "V", "Vanadio", 50.942, ElementCategory.TRANSITION, 5, 4),
        Element(24, "Cr", "Cromo", 51.996, ElementCategory.TRANSITION, 6, 4),
        Element(25, "Mn", "Manganeso", 54.938, ElementCategory.TRANSITION, 7, 4),
        Element(26, "Fe", "Hierro", 55.845, ElementCategory.TRANSITION, 8, 4),
        Element(27, "Co", "Cobalto", 58.933, ElementCategory.TRANSITION, 9, 4),
        Element(28, "Ni", "Níquel", 58.693, ElementCategory.TRANSITION, 10, 4),
        Element(29, "Cu", "Cobre", 63.546, ElementCategory.TRANSITION, 11, 4),
        Element(30, "Zn", "Zinc", 65.38, ElementCategory.TRANSITION, 12, 4),
        Element(31, "Ga", "Galio", 69.723, ElementCategory.POST_TRANSITION, 13, 4),
        Element(32, "Ge", "Germanio", 72.630, ElementCategory.METALLOID, 14, 4),
        Element(33, "As", "Arsénico", 74.922, ElementCategory.METALLOID, 15, 4),
        Element(34, "Se", "Selenio", 78.971, ElementCategory.NONMETAL, 16, 4),
        Element(35, "Br", "Bromo", 79.904, ElementCategory.HALOGEN, 17, 4),
        Element(36, "Kr", "Criptón", 83.798, ElementCategory.NOBLE, 18, 4),
        Element(37, "Rb", "Rubidio", 85.468, ElementCategory.ALKALI, 1, 5),
        Element(38, "Sr", "Estroncio", 87.62, ElementCategory.ALKALINE, 2, 5),
        Element(39, "Y", "Itrio", 88.906, ElementCategory.TRANSITION, 3, 5),
        Element(40, "Zr", "Circonio", 91.224, ElementCategory.TRANSITION, 4, 5),
        Element(41, "Nb", "Niobio", 92.906, ElementCategory.TRANSITION, 5, 5),
        Element(42, "Mo", "Molibdeno", 95.95, ElementCategory.TRANSITION, 6, 5),
        Element(43, "Tc", "Tecnecio", 98.0, ElementCategory.TRANSITION, 7, 5),
        Element(44, "Ru", "Rutenio", 101.07, ElementCategory.TRANSITION, 8, 5),
        Element(45, "Rh", "Rodio", 102.91, ElementCategory.TRANSITION, 9, 5),
        Element(46, "Pd", "Paladio", 106.42, ElementCategory.TRANSITION, 10, 5),
        Element(47, "Ag", "Plata", 107.87, ElementCategory.TRANSITION, 11, 5),
        Element(48, "Cd", "Cadmio", 112.41, ElementCategory.TRANSITION, 12, 5),
        Element(49, "In", "Indio", 114.82, ElementCategory.POST_TRANSITION, 13, 5),
        Element(50, "Sn", "Estaño", 118.71, ElementCategory.POST_TRANSITION, 14, 5),
        Element(51, "Sb", "Antimonio", 121.76, ElementCategory.METALLOID, 15, 5),
        Element(52, "Te", "Telurio", 127.60, ElementCategory.METALLOID, 16, 5),
        Element(53, "I", "Yodo", 126.90, ElementCategory.HALOGEN, 17, 5),
        Element(54, "Xe", "Xenón", 131.29, ElementCategory.NOBLE, 18, 5),
        Element(55, "Cs", "Cesio", 132.91, ElementCategory.ALKALI, 1, 6),
        Element(56, "Ba", "Bario", 137.33, ElementCategory.ALKALINE, 2, 6),
        Element(57, "La", "Lantano", 138.91, ElementCategory.LANTHANIDE, 3, 6),
        Element(58, "Ce", "Cerio", 140.12, ElementCategory.LANTHANIDE, 3, 6),
        Element(59, "Pr", "Praseodimio", 140.91, ElementCategory.LANTHANIDE, 3, 6),
        Element(60, "Nd", "Neodimio", 144.24, ElementCategory.LANTHANIDE, 3, 6),
        Element(61, "Pm", "Prometio", 145.0, ElementCategory.LANTHANIDE, 3, 6),
        Element(62, "Sm", "Samario", 150.36, ElementCategory.LANTHANIDE, 3, 6),
        Element(63, "Eu", "Europio", 151.96, ElementCategory.LANTHANIDE, 3, 6),
        Element(64, "Gd", "Gadolinio", 157.25, ElementCategory.LANTHANIDE, 3, 6),
        Element(65, "Tb", "Terbio", 158.93, ElementCategory.LANTHANIDE, 3, 6),
        Element(66, "Dy", "Disprosio", 162.50, ElementCategory.LANTHANIDE, 3, 6),
        Element(67, "Ho", "Holmio", 164.93, ElementCategory.LANTHANIDE, 3, 6),
        Element(68, "Er", "Erbio", 167.26, ElementCategory.LANTHANIDE, 3, 6),
        Element(69, "Tm", "Tulio", 168.93, ElementCategory.LANTHANIDE, 3, 6),
        Element(70, "Yb", "Iterbio", 173.05, ElementCategory.LANTHANIDE, 3, 6),
        Element(71, "Lu", "Lutecio", 174.97, ElementCategory.LANTHANIDE, 3, 6),
        Element(72, "Hf", "Hafnio", 178.49, ElementCategory.TRANSITION, 4, 6),
        Element(73, "Ta", "Tántalo", 180.95, ElementCategory.TRANSITION, 5, 6),
        Element(74, "W", "Wolframio", 183.84, ElementCategory.TRANSITION, 6, 6),
        Element(75, "Re", "Renio", 186.21, ElementCategory.TRANSITION, 7, 6),
        Element(76, "Os", "Osmio", 190.23, ElementCategory.TRANSITION, 8, 6),
        Element(77, "Ir", "Iridio", 192.22, ElementCategory.TRANSITION, 9, 6),
        Element(78, "Pt", "Platino", 195.08, ElementCategory.TRANSITION, 10, 6),
        Element(79, "Au", "Oro", 196.97, ElementCategory.TRANSITION, 11, 6),
        Element(80, "Hg", "Mercurio", 200.59, ElementCategory.TRANSITION, 12, 6),
        Element(81, "Tl", "Talio", 204.38, ElementCategory.POST_TRANSITION, 13, 6),
        Element(82, "Pb", "Plomo", 207.2, ElementCategory.POST_TRANSITION, 14, 6),
        Element(83, "Bi", "Bismuto", 208.98, ElementCategory.POST_TRANSITION, 15, 6),
        Element(84, "Po", "Polonio", 209.0, ElementCategory.POST_TRANSITION, 16, 6),
        Element(85, "At", "Astato", 210.0, ElementCategory.HALOGEN, 17, 6),
        Element(86, "Rn", "Radón", 222.0, ElementCategory.NOBLE, 18, 6),
        Element(87, "Fr", "Francio", 223.0, ElementCategory.ALKALI, 1, 7),
        Element(88, "Ra", "Radio", 226.0, ElementCategory.ALKALINE, 2, 7),
        Element(89, "Ac", "Actinio", 227.0, ElementCategory.ACTINIDE, 3, 7),
        Element(90, "Th", "Torio", 232.04, ElementCategory.ACTINIDE, 3, 7),
        Element(91, "Pa", "Protactinio", 231.04, ElementCategory.ACTINIDE, 3, 7),
        Element(92, "U", "Uranio", 238.03, ElementCategory.ACTINIDE, 3, 7),
        Element(93, "Np", "Neptunio", 237.0, ElementCategory.ACTINIDE, 3, 7),
        Element(94, "Pu", "Plutonio", 244.0, ElementCategory.ACTINIDE, 3, 7),
        Element(95, "Am", "Americio", 243.0, ElementCategory.ACTINIDE, 3, 7),
        Element(96, "Cm", "Curio", 247.0, ElementCategory.ACTINIDE, 3, 7),
        Element(97, "Bk", "Berkelio", 247.0, ElementCategory.ACTINIDE, 3, 7),
        Element(98, "Cf", "Californio", 251.0, ElementCategory.ACTINIDE, 3, 7),
        Element(99, "Es", "Einstenio", 252.0, ElementCategory.ACTINIDE, 3, 7),
        Element(100, "Fm", "Fermio", 257.0, ElementCategory.ACTINIDE, 3, 7),
        Element(101, "Md", "Mendelevio", 258.0, ElementCategory.ACTINIDE, 3, 7),
        Element(102, "No", "Nobelio", 259.0, ElementCategory.ACTINIDE, 3, 7),
        Element(103, "Lr", "Lawrencio", 266.0, ElementCategory.ACTINIDE, 3, 7),
        Element(104, "Rf", "Rutherfordio", 267.0, ElementCategory.TRANSITION, 4, 7),
        Element(105, "Db", "Dubnio", 268.0, ElementCategory.TRANSITION, 5, 7),
        Element(106, "Sg", "Seaborgio", 269.0, ElementCategory.TRANSITION, 6, 7),
        Element(107, "Bh", "Bohrio", 270.0, ElementCategory.TRANSITION, 7, 7),
        Element(108, "Hs", "Hassio", 269.0, ElementCategory.TRANSITION, 8, 7),
        Element(109, "Mt", "Meitnerio", 278.0, ElementCategory.TRANSITION, 9, 7),
        Element(110, "Ds", "Darmstatio", 281.0, ElementCategory.TRANSITION, 10, 7),
        Element(111, "Rg", "Roentgenio", 282.0, ElementCategory.TRANSITION, 11, 7),
        Element(112, "Cn", "Copernicio", 285.0, ElementCategory.TRANSITION, 12, 7),
        Element(113, "Nh", "Nihonio", 286.0, ElementCategory.POST_TRANSITION, 13, 7),
        Element(114, "Fl", "Flerovio", 289.0, ElementCategory.POST_TRANSITION, 14, 7),
        Element(115, "Mc", "Moscovio", 290.0, ElementCategory.POST_TRANSITION, 15, 7),
        Element(116, "Lv", "Livermorio", 293.0, ElementCategory.POST_TRANSITION, 16, 7),
        Element(117, "Ts", "Teneso", 294.0, ElementCategory.HALOGEN, 17, 7),
        Element(118, "Og", "Oganesón", 294.0, ElementCategory.NOBLE, 18, 7),
    )

    private val bySymbol: Map<String, Element> = elements.associateBy { element -> element.symbol.lowercase() }

    fun byNumber(number: Int): Element? = elements.firstOrNull { element -> element.number == number }

    fun findBySymbol(symbol: String): Element? = bySymbol[symbol.trim().lowercase()]

    fun search(query: String): List<Element> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return elements
        return elements.filter { element ->
            element.name.lowercase().contains(q) ||
                element.symbol.lowercase().contains(q) ||
                element.number.toString() == q
        }
    }

    fun molesFromMass(massG: Double, molarMassGPerMol: Double): Double? {
        if (!massG.isFinite() || !molarMassGPerMol.isFinite()) return null
        if (massG < 0.0 || molarMassGPerMol <= 0.0) return null
        return massG / molarMassGPerMol
    }

    fun massFromMoles(moles: Double, molarMassGPerMol: Double): Double? {
        if (!moles.isFinite() || !molarMassGPerMol.isFinite()) return null
        if (moles < 0.0 || molarMassGPerMol <= 0.0) return null
        return moles * molarMassGPerMol
    }

    fun molarity(moles: Double, volumeL: Double): Double? {
        if (!moles.isFinite() || !volumeL.isFinite()) return null
        if (moles < 0.0 || volumeL <= 0.0) return null
        return moles / volumeL
    }

    fun solutionForMolarity(
        molarity: Double,
        volumeL: Double,
        molarMassGPerMol: Double,
    ): SolutionResult? {
        if (!molarity.isFinite() || !volumeL.isFinite() || !molarMassGPerMol.isFinite()) return null
        if (molarity < 0.0 || volumeL <= 0.0 || molarMassGPerMol <= 0.0) return null
        val mass = molarity * volumeL * molarMassGPerMol
        return SolutionResult(
            molarity = molarity,
            volumeL = volumeL,
            molarMass = molarMassGPerMol,
            massG = mass,
        )
    }

    fun dilution(
        initialMolarity: Double,
        initialVolumeL: Double,
        finalMolarity: Double,
    ): DilutionResult? {
        if (!initialMolarity.isFinite() || !initialVolumeL.isFinite() || !finalMolarity.isFinite()) return null
        if (initialMolarity <= 0.0 || initialVolumeL <= 0.0 || finalMolarity <= 0.0) return null
        val finalVolume = initialMolarity * initialVolumeL / finalMolarity
        if (finalVolume < initialVolumeL) return null
        return DilutionResult(
            initialMolarity = initialMolarity,
            initialVolumeL = initialVolumeL,
            finalMolarity = finalMolarity,
            finalVolumeL = finalVolume,
            solventToAddL = finalVolume - initialVolumeL,
        )
    }

    /** Búsqueda de molaridad o masa cercana en la tabla periódica, si existe. */
    fun atomicMassFor(symbolOrName: String): Double? {
        val q = symbolOrName.trim()
        if (q.isEmpty()) return null
        findBySymbol(q)?.let { element -> return element.mass }
        return elements.firstOrNull { element -> element.name.equals(q, ignoreCase = true) }?.mass
    }

    /** Comprueba si un valor de molaridad está en un rango razonable (0,0001 a 20 M). */
    fun isReasonableMolarity(value: Double): Boolean = abs(value) >= 0.0001 && value <= 20.0
}
