package com.jobpilot.app.automation

import java.util.Locale

/**
 * Pure, JVM-testable recipient guard for referral/application emails.
 *
 * Hard-blocks job-board domains (no scraping board mailboxes) and generic
 * role prefixes (`complaints@`, `support@`, ...), and demotes generic
 * `info@` / `contact@` so a real person's work email is preferred.
 *
 * Default decision is CLEAR unless explicitly matched — this is a safety
 * filter on top of the existing verbatim-email-provenance guard, not a
 * replacement for it.
 */
object EmailRecipientValidator {

    enum class Classification {
        /** Never send to this address. */
        BLOCKED,
        /** Allowed but deprioritized behind a resolved personal email. */
        DEMOTED,
        /** Safe to send. */
        CLEAR
    }

    /** Job-board / aggregator domains whose mailboxes are never a real referrer. */
    private val JOB_BOARD_DOMAINS = setOf(
        "internshala.com", "naukri.com", "linkedin.com", "indeed.com",
        "unstop.com", "wellfound.com", "instahyre.com", "glassdoor.com",
        "monster.com", "foundit.in", "shiny.com", "cutshort.io"
    )

    /** Non-human role mailboxes that must never receive outreach. */
    private val GENERIC_PREFIXES = setOf(
        "complaints", "support", "noreply", "no-reply", "privacy", "legal",
        "grievance", "help", "sales", "billing", "press", "security",
        "notifications", "mailer-daemon", "abuse", "postmaster"
    )

    /** Generic role/careers mailboxes — never valid as a personal human referrer. */
    private val ROLE_OR_CAREERS_PREFIXES = setOf(
        "careers", "career", "jobs", "hr", "talent", "recruiting", "recruitment",
        "people", "hiring", "info", "contact", "team", "admin", "hello",
        "enquiries", "inquiries"
    )

    /** Generic inbox mailboxes — allowed for direct apps (with warning), deprioritized. */
    private val DEMOTED_PREFIXES = setOf("info", "contact", "enquiries", "inquiries", "hello")

    private fun domainOf(email: String): String =
        email.substringAfterLast('@', "").trim().lowercase(Locale.US)

    private fun prefixOf(email: String): String =
        email.substringBefore('@', "").trim().lowercase(Locale.US)

    fun isJobBoardDomain(domain: String): Boolean {
        val d = domain.trim().lowercase(Locale.US)
        if (d.isBlank()) return false
        return JOB_BOARD_DOMAINS.any { board -> d == board || d.endsWith(".$board") }
    }

    /** True when the mailbox is a generic careers/HR/company role inbox rather than a named person. */
    fun isRoleOrCareersMailbox(email: String): Boolean {
        val clean = email.trim()
        if (!clean.contains('@')) return false
        return prefixOf(clean) in ROLE_OR_CAREERS_PREFIXES
    }

    /**
     * Classifies a recipient email address.
     */
    fun classify(email: String): Classification {
        val clean = email.trim()
        if (!clean.contains('@')) return Classification.BLOCKED
        val domain = domainOf(clean)
        val prefix = prefixOf(clean)
        if (domain.isBlank() || prefix.isBlank()) return Classification.BLOCKED
        if (isJobBoardDomain(domain)) return Classification.BLOCKED
        if (prefix in GENERIC_PREFIXES) return Classification.BLOCKED
        if (prefix in DEMOTED_PREFIXES) return Classification.DEMOTED
        return Classification.CLEAR
    }

    /** True when the address must never be used as a recipient. */
    fun isBlocked(email: String): Boolean = classify(email) == Classification.BLOCKED

    /**
     * Strict referral policy: blocks ALL job-board domains (incl. subdomains),
     * generic prefixes, AND generic role/careers mailboxes (`careers@`, `hr@`, `jobs@`, etc.).
     */
    fun isBlockedForReferral(email: String): Boolean =
        isBlocked(email) || isRoleOrCareersMailbox(email)

    /**
     * Direct-application policy: blocks job-board domains and generic complaint/support prefixes;
     * role mailboxes (`careers@`, `hr@`) are permitted only with explicit UI warning.
     */
    fun isBlockedForDirectApplication(email: String): Boolean = isBlocked(email)

    /** True when the address is a generic inbox that should be deprioritized. */
    fun isDemoted(email: String): Boolean = classify(email) == Classification.DEMOTED

    /** Returns only addresses that are not BLOCKED (keeps CLEAR and DEMOTED), de-duplicated. */
    fun filterClearEmails(emails: Iterable<String>): List<String> =
        emails.filter { !isBlocked(it) }.distinct().toList()
}
