package com.jobpilot.automation.webview

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.gson.Gson
import com.jobpilot.automation.gemini.GeminiClient
import com.jobpilot.data.db.entities.ResumeProfileEntity
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

class SmartApplyWebView(
    private val context: Context,
    private val activity: Activity,
    private val webView: WebView,
    private val geminiClient: GeminiClient,
    private val resumeProfile: ResumeProfileEntity
) {
    
    private val gson = Gson()
    private val executor = Executors.newSingleThreadExecutor()
    
    private var onFormDetected: ((FormFields) -> Unit)? = null
    private var onFillComplete: ((Boolean) -> Unit)? = null
    private var onScreenshotReady: ((Bitmap) -> Unit)? = null
    private var currentFormFields: FormFields? = null
    private var isFilling = false
    
    init {
        setupWebView()
    }
    
    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        
        webView.addJavascriptInterface(WebAppInterface(), "JobPilot")
        
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress == 100) {
                    injectFieldDetectionScript()
                }
            }
        }
        
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                if (url.startsWith("mailto:") || url.startsWith("tel:")) {
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(intent)
                    return true
                }
                return false
            }
            
            override fun onPageFinished(view: WebView, url: String) {
                injectFieldDetectionScript()
            }
        }
    }
    
    fun loadUrl(url: String) {
        webView.loadUrl(url)
    }
    
    fun setOnFormDetected(listener: (FormFields) -> Unit) {
        onFormDetected = listener
    }
    
    fun setOnFillComplete(listener: (Boolean) -> Unit) {
        onFillComplete = listener
    }
    
    fun setOnScreenshotReady(listener: (Bitmap) -> Unit) {
        onScreenshotReady = listener
    }
    
    private fun injectFieldDetectionScript() {
        val script = """
            (function() {
                function getFieldInfo(element) {
                    var info = {
                        tag: element.tagName.toLowerCase(),
                        type: element.type || '',
                        id: element.id || '',
                        name: element.name || '',
                        placeholder: element.placeholder || '',
                        label: '',
                        ariaLabel: element.getAttribute('aria-label') || '',
                        value: element.value || '',
                        required: element.required || false,
                        visible: isVisible(element),
                        selector: getSelector(element)
                    };
                    
                    // Try to find associated label
                    if (element.id) {
                        var label = document.querySelector('label[for="' + element.id + '"]');
                        if (label) info.label = label.innerText.trim();
                    }
                    if (!info.label && element.parentElement) {
                        var parentLabel = element.parentElement.closest('label');
                        if (parentLabel) info.label = parentLabel.innerText.trim();
                    }
                    
                    // For contenteditable
                    if (element.isContentEditable) {
                        info.value = element.innerText.trim();
                    }
                    
                    return info;
                }
                
                function isVisible(element) {
                    var style = window.getComputedStyle(element);
                    return style.display !== 'none' && style.visibility !== 'hidden' && 
                           style.opacity !== '0' && element.offsetWidth > 0 && element.offsetHeight > 0;
                }
                
                function getSelector(element) {
                    if (element.id) return '#' + element.id;
                    if (element.name) return '[name="' + element.name + '"]';
                    var path = [];
                    while (element && element.nodeType === Node.ELEMENT_NODE) {
                        var selector = element.tagName.toLowerCase();
                        if (element.id) {
                            selector += '#' + element.id;
                            path.unshift(selector);
                            break;
                        } else {
                            var siblings = Array.from(element.parentNode?.children || []).filter(function(el) { return el.tagName === element.tagName; });
                            if (siblings.length > 1) {
                                selector += ':nth-of-type(' + (siblings.indexOf(element) + 1) + ')';
                            }
                            path.unshift(selector);
                        }
                        element = element.parentElement;
                    }
                    return path.join(' > ');
                }
                
                var fields = [];
                var selectors = 'input:not([type="hidden"]):not([type="submit"]):not([type="button"]):not([type="reset"]):not([type="checkbox"]):not([type="radio"]), textarea, select, [contenteditable="true"]';
                var elements = document.querySelectorAll(selectors);
                
                for (var i = 0; i < elements.length; i++) {
                    var el = elements[i];
                    if (isVisible(el)) {
                        fields.push(getFieldInfo(el));
                    }
                }
                
                // Also detect file inputs for resume upload
                var fileInputs = document.querySelectorAll('input[type="file"]');
                for (var j = 0; j < fileInputs.length; j++) {
                    if (isVisible(fileInputs[j])) {
                        fields.push(getFieldInfo(fileInputs[j]));
                    }
                }
                
                return fields;
            })()
        """.trimIndent()
        
        webView.evaluateJavascript(script) { result ->
            parseFieldDetectionResult(result)
        }
    }
    
    private fun parseFieldDetectionResult(jsonResult: String) {
        try {
            val cleaned = jsonResult.trim()
                .removeSurrounding("\"")
                .replace("\\\"", "\"")
                .replace("\\n", "")
                .replace("\\t", "")
            
            val fieldsArray = gson.fromJson(cleaned, Array<DetectedField>::class.java)
            val fields = fieldsArray.toList()
            
            val mappedFields = mapFieldsToResumeData(fields)
            currentFormFields = mappedFields
            
            onFormDetected?.invoke(mappedFields)
            
        } catch (e: Exception) {
            Log.e("SmartApplyWebView", "Failed to parse field detection result", e)
        }
    }
    
    private fun mapFieldsToResumeData(fields: List<DetectedField>): FormFields {
        val formFields = FormFields()
        
        for (field in fields) {
            val fieldType = classifyField(field)
            when (fieldType) {
                FieldType.NAME -> formFields.name = field
                FieldType.EMAIL -> formFields.email = field
                FieldType.PHONE -> formFields.phone = field
                FieldType.LINKEDIN -> formFields.linkedin = field
                FieldType.GITHUB -> formFields.github = field
                FieldType.PORTFOLIO -> formFields.portfolio = field
                FieldType.LOCATION -> formFields.location = field
                FieldType.EDUCATION -> formFields.education.add(field)
                FieldType.EXPERIENCE -> formFields.experience.add(field)
                FieldType.SKILLS -> formFields.skills.add(field)
                FieldType.COVER_LETTER -> formFields.coverLetter = field
                FieldType.RESUME_UPLOAD -> formFields.resumeUpload = field
                else -> formFields.other.add(field)
            }
        }
        
        return formFields
    }
    
    private fun classifyField(field: DetectedField): FieldType {
        val searchText = "${field.id} ${field.name} ${field.label} ${field.placeholder} ${field.ariaLabel}".lowercase()
        
        return when {
            searchText.matches(Regex(".*(first.?name|given.?name|fname).*")) -> FieldType.NAME
            searchText.matches(Regex(".*(last.?name|surname|family.?name|lname).*")) -> FieldType.NAME
            searchText.matches(Regex(".*(full.?name|name).*(?!user).*")) -> FieldType.NAME
            searchText.contains("email") -> FieldType.EMAIL
            searchText.matches(Regex(".*(phone|mobile|tel|contact).*")) -> FieldType.PHONE
            searchText.contains("linkedin") -> FieldType.LINKEDIN
            searchText.contains("github") -> FieldType.GITHUB
            searchText.matches(Regex(".*(portfolio|website|personal.?site).*")) -> FieldType.PORTFOLIO
            searchText.matches(Regex(".*(location|city|address|state|country|zip).*")) -> FieldType.LOCATION
            searchText.matches(Regex(".*(education|degree|university|college|school|gpa|cgpa).*")) -> FieldType.EDUCATION
            searchText.matches(Regex(".*(experience|work|employment|job|position|role|company).*")) -> FieldType.EXPERIENCE
            searchText.matches(Regex(".*(skill|technology|tech.?stack|language|framework|tool).*")) -> FieldType.SKILLS
            searchText.matches(Regex(".*(cover.?letter|message|motivation|why.?us|why.?you|additional).*")) -> FieldType.COVER_LETTER
            searchText.matches(Regex(".*(resume|cv|upload|file).*")) && field.type == "file" -> FieldType.RESUME_UPLOAD
            else -> FieldType.OTHER
        }
    }
    
    fun autoFillWithAI(jobDescription: String) {
        if (isFilling) return
        isFilling = true
        
        val formFields = currentFormFields ?: return
        
        executor.execute {
            try {
                val filledFields = fillFieldsWithAI(formFields, jobDescription)
                
                activity.runOnUiThread {
                    applyFilledFields(filledFields)
                    onFillComplete?.invoke(true)
                    isFilling = false
                }
            } catch (e: Exception) {
                activity.runOnUiThread {
                    onFillComplete?.invoke(false)
                    isFilling = false
                }
            }
        }
    }
    
    private suspend fun fillFieldsWithAI(formFields: FormFields, jobDescription: String): FilledFormFields {
        // Generate field-specific answers using Gemini
        val prompt = buildFieldFillPrompt(formFields, jobDescription)
        
        // For now, use direct mapping from resume profile
        // In production, this would call Gemini for each field
        return FilledFormFields(
            name = resumeProfile.fullName,
            email = resumeProfile.email,
            phone = resumeProfile.phone,
            linkedin = resumeProfile.linkedinUrl,
            github = resumeProfile.githubUrl,
            portfolio = resumeProfile.portfolioUrl,
            location = resumeProfile.location,
            education = buildEducationText(),
            experience = buildExperienceText(),
            skills = buildSkillsText(),
            coverLetter = generateCoverLetter(jobDescription)
        )
    }
    
    private fun buildFieldFillPrompt(formFields: FormFields, jobDescription: String): String {
        return """
            Given the following job description and form fields, provide appropriate values for each field.
            Job Description: $jobDescription
            
            Form Fields:
            ${formFields.toJson()}
            
            Return JSON with field values.
        """.trimIndent()
    }
    
    private fun buildEducationText(): String {
        return try {
            val eduArray = com.google.gson.JsonParser.parseString(resumeProfile.educationJson).asJsonArray
            eduArray.joinToString("\n") { item ->
                val obj = item.asJsonObject
                "${obj.get("degree")?.asString ?: ""} in ${obj.get("field")?.asString ?: ""} from ${obj.get("institution")?.asString ?: ""} (${obj.get("startDate")?.asString ?: ""} - ${obj.get("endDate")?.asString ?: ""})"
            }
        } catch (e: Exception) {
            ""
        }
    }
    
    private fun buildExperienceText(): String {
        return try {
            val expArray = com.google.gson.JsonParser.parseString(resumeProfile.experienceJson).asJsonArray
            expArray.joinToString("\n\n") { item ->
                val obj = item.asJsonObject
                "${obj.get("title")?.asString ?: ""} at ${obj.get("company")?.asString ?: ""}\n${obj.get("bullets")?.asJsonArray?.joinToString("\n") { "- ${it.asString}" } ?: ""}"
            }
        } catch (e: Exception) {
            ""
        }
    }
    
    private fun buildSkillsText(): String {
        return try {
            val skillsArray = com.google.gson.JsonParser.parseString(resumeProfile.skillsJson).asJsonArray
            skillsArray.joinToString(", ") { it.asString }
        } catch (e: Exception) {
            ""
        }
    }
    
    private fun generateCoverLetter(jobDescription: String): String {
        // Simplified - in production would use Gemini
        return """
            Dear Hiring Team,
            
            I am writing to express my interest in this position. My background in ${resumeProfile.summary.takeIf { it.isNotBlank() } ?: "software development"} aligns well with your requirements.
            
            Key highlights:
            ${buildExperienceText().lines().take(3).joinToString("\n")}
            
            I would welcome the opportunity to discuss how my skills can contribute to your team.
            
            Best regards,
            ${resumeProfile.fullName}
        """.trimIndent()
    }
    
    private fun applyFilledFields(filled: FilledFormFields) {
        val script = buildFillScript(filled)
        webView.evaluateJavascript(script) { _ -> }
    }
    
    private fun buildFillScript(filled: FilledFormFields): String {
        val fields = currentFormFields ?: return ""
        val commands = mutableListOf<String>()
        
        fun addFill(field: DetectedField?, value: String, fieldName: String) {
            field?.let { f ->
                if (value.isNotBlank()) {
                    val escapedValue = value.replace("'", "\\'").replace("\n", "\\n").replace("\"", "\\\"")
                    when (f.tag) {
                        "input", "textarea" -> {
                            commands.add("""
                                (function() {
                                    var el = document.querySelector('${f.selector.replace("'", "\\'")}');
                                    if (el) {
                                        el.value = '$escapedValue';
                                        el.dispatchEvent(new Event('input', { bubbles: true }));
                                        el.dispatchEvent(new Event('change', { bubbles: true }));
                                    }
                                })();
                            """.trimIndent())
                        }
                        "select" -> {
                            commands.add("""
                                (function() {
                                    var el = document.querySelector('${f.selector.replace("'", "\\'")}');
                                    if (el) {
                                        for (var i = 0; i < el.options.length; i++) {
                                            if (el.options[i].text.includes('$escapedValue') || el.options[i].value.includes('$escapedValue')) {
                                                el.selectedIndex = i;
                                                el.dispatchEvent(new Event('change', { bubbles: true }));
                                                break;
                                            }
                                        }
                                    }
                                })();
                            """.trimIndent())
                        }
                    }
                }
            }
        }
        
        addFill(fields.name, filled.name, "name")
        addFill(fields.email, filled.email, "email")
        addFill(fields.phone, filled.phone, "phone")
        addFill(fields.linkedin, filled.linkedin, "linkedin")
        addFill(fields.github, filled.github, "github")
        addFill(fields.portfolio, filled.portfolio, "portfolio")
        addFill(fields.location, filled.location, "location")
        addFill(fields.coverLetter, filled.coverLetter, "coverLetter")
        
        // For education, experience, skills - fill if single textarea
        fields.education.firstOrNull()?.let { addFill(it, filled.education, "education") }
        fields.experience.firstOrNull()?.let { addFill(it, filled.experience, "experience") }
        fields.skills.firstOrNull()?.let { addFill(it, filled.skills, "skills") }
        
        return commands.joinToString("\n")
    }
    
    fun captureScreenshot(): Bitmap {
        val bitmap = Bitmap.createBitmap(webView.width, webView.height, Bitmap.Config.ARGB_8888)
        webView.draw(android.graphics.Canvas(bitmap))
        onScreenshotReady?.invoke(bitmap)
        return bitmap
    }
    
    fun saveAsPdf(fileName: String): String {
        // Use PrintManager to save as PDF (API 19+)
        // This is a placeholder - actual implementation needs PrintManager
        return ""
    }
    
    inner class WebAppInterface {
        @JavascriptInterface
        fun postMessage(message: String) {
            // Handle messages from web page if needed
        }
    }
    
    data class DetectedField(
        val tag: String,
        val type: String,
        val id: String,
        val name: String,
        val placeholder: String,
        val label: String,
        val ariaLabel: String,
        val value: String,
        val required: Boolean,
        val visible: Boolean,
        val selector: String
    )
    
    enum class FieldType {
        NAME, EMAIL, PHONE, LINKEDIN, GITHUB, PORTFOLIO, LOCATION,
        EDUCATION, EXPERIENCE, SKILLS, COVER_LETTER, RESUME_UPLOAD, OTHER
    }
    
    data class FormFields(
        var name: DetectedField? = null,
        var email: DetectedField? = null,
        var phone: DetectedField? = null,
        var linkedin: DetectedField? = null,
        var github: DetectedField? = null,
        var portfolio: DetectedField? = null,
        var location: DetectedField? = null,
        val education: MutableList<DetectedField> = mutableListOf(),
        val experience: MutableList<DetectedField> = mutableListOf(),
        val skills: MutableList<DetectedField> = mutableListOf(),
        var coverLetter: DetectedField? = null,
        var resumeUpload: DetectedField? = null,
        val other: MutableList<DetectedField> = mutableListOf()
    ) {
        fun toJson(): String = gson.toJson(this)
    }
    
    data class FilledFormFields(
        val name: String,
        val email: String,
        val phone: String,
        val linkedin: String,
        val github: String,
        val portfolio: String,
        val location: String,
        val education: String,
        val experience: String,
        val skills: String,
        val coverLetter: String
    )
}