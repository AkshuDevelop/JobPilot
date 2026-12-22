package com.jobpilot.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

/**
 * Clean 3-step architectural onboarding & autofill profile wizard.
 * Shown automatically on first launch and re-openable anytime from Profile.
 */
@Composable
fun OnboardingScreen(
    initialProfile: ApplicantProfile,
    isEditMode: Boolean,
    isUploadingResume: Boolean,
    onUploadResumePdf: () -> Unit,
    onSave: (ApplicantProfile) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var step by remember { mutableIntStateOf(0) } // 0 = Identity, 1 = Education, 2 = Work & Q&A
    var profile by remember { mutableStateOf(initialProfile) }

    // Allow newly extracted resume PDF fields to pre-fill empty inputs cleanly
    LaunchedEffect(initialProfile) {
        profile = profile.copy(
            fullName = profile.fullName.ifBlank { initialProfile.fullName },
            email = profile.email.ifBlank { initialProfile.email },
            phone = profile.phone.ifBlank { initialProfile.phone },
            currentLocation = profile.currentLocation.ifBlank { initialProfile.currentLocation },
            linkedInUrl = profile.linkedInUrl.ifBlank { initialProfile.linkedInUrl },
            githubUrl = profile.githubUrl.ifBlank { initialProfile.githubUrl },
            portfolioUrl = profile.portfolioUrl.ifBlank { initialProfile.portfolioUrl },
            college = profile.college.ifBlank { initialProfile.college },
            degree = profile.degree.ifBlank { initialProfile.degree },
            branch = profile.branch.ifBlank { initialProfile.branch },
            graduationYear = profile.graduationYear.ifBlank { initialProfile.graduationYear },
            cgpa = profile.cgpa.ifBlank { initialProfile.cgpa },
            twelfthSchool = profile.twelfthSchool.ifBlank { initialProfile.twelfthSchool },
            twelfthPercentage = profile.twelfthPercentage.ifBlank { initialProfile.twelfthPercentage },
            tenthSchool = profile.tenthSchool.ifBlank { initialProfile.tenthSchool },
            tenthPercentage = profile.tenthPercentage.ifBlank { initialProfile.tenthPercentage },
            skillsSummary = profile.skillsSummary.ifBlank { initialProfile.skillsSummary }
        )
    }

    val stepTitles = listOf("Identity & Links", "Education & Marks", "Work & Q&A")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Header + Progress dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEditMode) "Edit Autofill Profile" else "Welcome to JobPilot",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "Step ${step + 1} of 3 · ${stepTitles[step]}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
            if (isEditMode && onClose != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.tile)
                        .border(0.75.dp, colors.borderHairline, CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (idx <= step) colors.cta else colors.tile)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "onboarding_step"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (currentStep) {
                        0 -> {
                            ArchitecturalCard(contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Fastest setup",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Upload your Master Resume PDF to pre-fill fields automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    SecondaryPillButton(
                                        text = if (isUploadingResume) "Reading..." else "Upload PDF",
                                        leadingIcon = Icons.Outlined.Description,
                                        enabled = !isUploadingResume,
                                        onClick = onUploadResumePdf
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = profile.fullName,
                                onValueChange = { profile = profile.copy(fullName = it) },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.email,
                                onValueChange = { profile = profile.copy(email = it) },
                                label = { Text("Email address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.phone,
                                onValueChange = { profile = profile.copy(phone = it) },
                                label = { Text("Phone / Mobile") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.currentLocation,
                                onValueChange = { profile = profile.copy(currentLocation = it) },
                                label = { Text("Current City (e.g. Delhi, Bangalore)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.linkedInUrl,
                                onValueChange = { profile = profile.copy(linkedInUrl = it) },
                                label = { Text("LinkedIn URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.githubUrl,
                                onValueChange = { profile = profile.copy(githubUrl = it) },
                                label = { Text("GitHub URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = profile.portfolioUrl,
                                onValueChange = { profile = profile.copy(portfolioUrl = it) },
                                label = { Text("Portfolio / Website URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        1 -> {
                            Text(
                                text = "Saved locally and used automatically by Smart Apply to fill college, CGPA, 12th, and 10th fields.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            OutlinedTextField(
                                value = profile.college,
                                onValueChange = { profile = profile.copy(college = it) },
                                label = { Text("College / University") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.degree,
                                    onValueChange = { profile = profile.copy(degree = it) },
                                    label = { Text("Degree (e.g. B.Tech)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = profile.branch,
                                    onValueChange = { profile = profile.copy(branch = it) },
                                    label = { Text("Branch (e.g. CSE)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.graduationYear,
                                    onValueChange = { profile = profile.copy(graduationYear = it) },
                                    label = { Text("Grad Year") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = profile.cgpa,
                                    onValueChange = { profile = profile.copy(cgpa = it) },
                                    label = { Text("CGPA / %") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            SectionHeaderLabel("Class XII (12th)")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.twelfthSchool,
                                    onValueChange = { profile = profile.copy(twelfthSchool = it) },
                                    label = { Text("12th School") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = profile.twelfthPercentage,
                                    onValueChange = { profile = profile.copy(twelfthPercentage = it) },
                                    label = { Text("12th %") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            SectionHeaderLabel("Class X (10th)")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.tenthSchool,
                                    onValueChange = { profile = profile.copy(tenthSchool = it) },
                                    label = { Text("10th School") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = profile.tenthPercentage,
                                    onValueChange = { profile = profile.copy(tenthPercentage = it) },
                                    label = { Text("10th %") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        2 -> {
                            OutlinedTextField(
                                value = profile.currentRole,
                                onValueChange = { profile = profile.copy(currentRole = it) },
                                label = { Text("Current Role / What you do") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.yearsExperience,
                                    onValueChange = { profile = profile.copy(yearsExperience = it) },
                                    label = { Text("Years Experience") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = profile.availability,
                                    onValueChange = { profile = profile.copy(availability = it) },
                                    label = { Text("Notice / Availability") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            SectionHeaderLabel("Willing to relocate?")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Yes", "No", "Open to discuss").forEach { option ->
                                    val active = profile.willingToRelocate.equals(option, ignoreCase = true)
                                    StatusPill(
                                        text = option,
                                        containerColor = if (active) colors.cta else colors.tile,
                                        contentColor = if (active) colors.ctaText else colors.textPrimary,
                                        modifier = Modifier.clickable {
                                            profile = profile.copy(willingToRelocate = option)
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = profile.workAuthorization,
                                    onValueChange = { profile = profile.copy(workAuthorization = it) },
                                    label = { Text("Work Auth") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = profile.expectedCtcOrStipend,
                                    onValueChange = { profile = profile.copy(expectedCtcOrStipend = it) },
                                    label = { Text("Expected Stipend / CTC") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = profile.skillsSummary,
                                onValueChange = { profile = profile.copy(skillsSummary = it) },
                                label = { Text("Core skills (comma-separated)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = profile.bioPitch,
                                onValueChange = { profile = profile.copy(bioPitch = it) },
                                label = { Text("Short Bio / Pitch (used for 'About you' fields)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Bottom Navigation Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                SecondaryPillButton(
                    text = "Back",
                    onClick = { step-- },
                    modifier = Modifier.weight(1f)
                )
            }
            if (step < 2) {
                PrimaryPillButton(
                    text = "Next",
                    enabled = if (step == 0) profile.fullName.isNotBlank() else true,
                    onClick = { step++ },
                    modifier = Modifier.weight(if (step > 0) 1.6f else 1f)
                )
            } else {
                PrimaryPillButton(
                    text = if (isEditMode) "Save Profile" else "Save & Launch JobPilot",
                    enabled = profile.fullName.isNotBlank(),
                    onClick = { onSave(profile.copy(fullName = profile.fullName.trim())) },
                    modifier = Modifier.weight(1.8f)
                )
            }
        }
    }
}
