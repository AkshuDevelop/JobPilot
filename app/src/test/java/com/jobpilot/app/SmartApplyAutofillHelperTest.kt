package com.jobpilot.app

import com.jobpilot.app.automation.SmartApplyAutofillHelper
import com.jobpilot.app.data.model.ApplicantProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartApplyAutofillHelperTest {

    @Test
    fun buildRichFieldMap_mapsIdentityEducationMarksAndLinksAccurately() {
        val profile = ApplicantProfile(
            fullName = "Riya Nair",
            email = "riya.nair@example.com",
            phone = "+91-9876543210",
            currentLocation = "Noida, India",
            willingToRelocate = "Yes",
            linkedInUrl = "https://linkedin.com/in/riyanair",
            githubUrl = "https://github.com/riyanair",
            portfolioUrl = "https://riyanair.dev",
            college = "DTU",
            degree = "B.Tech",
            branch = "Computer Science",
            graduationYear = "2026",
            cgpa = "8.9",
            twelfthSchool = "DPS Noida",
            twelfthPercentage = "95.2%",
            tenthSchool = "DPS Noida",
            tenthPercentage = "96.4%",
            currentRole = "Android Developer Intern",
            yearsExperience = "0-1 years",
            availability = "Immediate",
            workAuthorization = "Indian Citizen",
            expectedCtcOrStipend = "30k/month",
            skillsSummary = "Kotlin, Jetpack Compose, Python, PyTorch",
            bioPitch = "Building offline-first Android apps and AI workflows."
        )

        val map = SmartApplyAutofillHelper.buildRichFieldMap(profile = profile, resume = null, job = null)

        assertEquals("Riya Nair", map["full name"])
        assertEquals("Riya", map["first name"])
        assertEquals("Nair", map["last name"])
        assertEquals("riya.nair@example.com", map["email"])
        assertEquals("+91-9876543210", map["phone number"])
        assertEquals("Noida, India", map["current city"])
        assertEquals("DTU", map["college name"])
        assertEquals("B.Tech", map["degree"])
        assertEquals("Computer Science", map["branch"])
        assertEquals("2026", map["graduation year"])
        assertEquals("8.9", map["cgpa"])
        assertEquals("95.2%", map["12th percentage"])
        assertEquals("96.4%", map["10th percentage"])
        assertEquals("https://linkedin.com/in/riyanair", map["linkedin url"])
        assertEquals("https://github.com/riyanair", map["github url"])
        assertEquals("https://riyanair.dev", map["portfolio"])
        assertEquals("Yes", map["willing to relocate"])
        assertEquals("Indian Citizen", map["work authorization"])
        assertFalse(map.values.any { it.equals("Your Name", ignoreCase = true) })
    }

    @Test
    fun buildRichFieldMap_blankProfileNeverOutputsYourName() {
        val map = SmartApplyAutofillHelper.buildRichFieldMap(
            profile = ApplicantProfile(),
            resume = null,
            job = null
        )

        assertFalse(map.containsKey("full name"))
        assertFalse(map.values.any { it.equals("Your Name", ignoreCase = true) })
        assertTrue(map["willing to relocate"] == "Yes")
        assertTrue(map["work authorization"] == "Indian Citizen")
    }
}
