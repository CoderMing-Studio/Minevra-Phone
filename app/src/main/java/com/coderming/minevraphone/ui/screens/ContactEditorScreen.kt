package com.coderming.minevraphone.ui.screens

import android.graphics.BitmapFactory
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.ContactDraft
import com.coderming.minevraphone.data.model.LabeledField
import com.coderming.minevraphone.ui.components.ContactPhotoLoader
import com.coderming.minevraphone.ui.components.bounceClick
import com.coderming.minevraphone.ui.theme.CallDeclineRed
import com.coderming.minevraphone.ui.theme.HyperBlueCheck
import com.coderming.minevraphone.ui.theme.HyperGreen
import kotlinx.coroutines.launch

@Composable
fun ContactEditorScreen(
    initialDraft: ContactDraft,
    isEditing: Boolean,
    onClose: () -> Unit,
    onSave: (ContactDraft) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var firstName by remember(initialDraft) { mutableStateOf(initialDraft.firstName) }
    var lastName by remember(initialDraft) { mutableStateOf(initialDraft.lastName) }
    var company by remember(initialDraft) { mutableStateOf(initialDraft.company) }
    var jobTitle by remember(initialDraft) { mutableStateOf(initialDraft.jobTitle) }
    var nickname by remember(initialDraft) { mutableStateOf(initialDraft.nickname) }
    var showJobAndNickname by remember(initialDraft) {
        mutableStateOf(initialDraft.jobTitle.isNotBlank() || initialDraft.nickname.isNotBlank())
    }

    val phones = remember(initialDraft) {
        mutableStateListOf<LabeledField>().apply {
            if (initialDraft.phones.isNotEmpty()) addAll(initialDraft.phones)
            else add(LabeledField("", "mobile", ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE))
        }
    }
    val emails = remember(initialDraft) {
        mutableStateListOf<LabeledField>().apply { addAll(initialDraft.emails) }
    }
    var birthday by remember(initialDraft) { mutableStateOf(initialDraft.birthday) }
    var showBirthday by remember(initialDraft) { mutableStateOf(initialDraft.birthday.isNotBlank()) }

    val addresses = remember(initialDraft) {
        mutableStateListOf<LabeledField>().apply { addAll(initialDraft.addresses) }
    }
    val websites = remember(initialDraft) {
        mutableStateListOf<String>().apply { addAll(initialDraft.websites) }
    }
    var note by remember(initialDraft) { mutableStateOf(initialDraft.note) }
    var showNote by remember(initialDraft) { mutableStateOf(initialDraft.note.isNotBlank()) }

    var photoBytes by remember(initialDraft) { mutableStateOf(initialDraft.photoBytes) }
    var photoPreview by remember(initialDraft) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(initialDraft.photoUri) {
        if (photoPreview == null && !initialDraft.photoUri.isNullOrBlank()) {
            photoPreview = ContactPhotoLoader.loadPhoto(context, initialDraft.photoUri)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bytes = ContactPhotoLoader.uriToJpegBytes(context, uri)
                if (bytes != null) {
                    photoBytes = bytes
                    photoPreview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
        }
    }

    val phoneLabels = listOf(
        "mobile" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
        "home" to ContactsContract.CommonDataKinds.Phone.TYPE_HOME,
        "work" to ContactsContract.CommonDataKinds.Phone.TYPE_WORK,
        "main" to ContactsContract.CommonDataKinds.Phone.TYPE_MAIN,
        "other" to ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
    )
    val emailLabels = listOf(
        "home" to ContactsContract.CommonDataKinds.Email.TYPE_HOME,
        "work" to ContactsContract.CommonDataKinds.Email.TYPE_WORK,
        "other" to ContactsContract.CommonDataKinds.Email.TYPE_OTHER
    )
    val addressLabels = listOf(
        "home" to ContactsContract.CommonDataKinds.StructuredPostal.TYPE_HOME,
        "work" to ContactsContract.CommonDataKinds.StructuredPostal.TYPE_WORK,
        "other" to ContactsContract.CommonDataKinds.StructuredPostal.TYPE_OTHER
    )

    val canSave = firstName.isNotBlank() ||
        lastName.isNotBlank() ||
        company.isNotBlank() ||
        phones.any { it.value.isNotBlank() } ||
        emails.any { it.value.isNotBlank() }

    val saveBtnColor by animateColorAsState(
        targetValue = if (canSave) HyperGreen else Color(0xFF2D593A),
        label = "SaveContactBtnColor"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = Color(0xFF141416)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar matching Screenshot 3: Close X | New Contact | Green Circular Checkmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .bounceClick(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = stringResource(if (isEditing) R.string.edit_contact else R.string.create_new_contact),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(saveBtnColor)
                        .bounceClick(pressedScale = 0.88f, enabled = canSave) {
                            onSave(
                                ContactDraft(
                                    contactId = initialDraft.contactId,
                                    firstName = firstName,
                                    lastName = lastName,
                                    company = company,
                                    jobTitle = jobTitle,
                                    nickname = nickname,
                                    phones = phones.toList(),
                                    emails = emails.toList(),
                                    birthday = if (showBirthday) birthday else "",
                                    addresses = addresses.toList(),
                                    websites = websites.toList(),
                                    note = if (showNote) note else "",
                                    photoUri = initialDraft.photoUri,
                                    photoBytes = photoBytes
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_save),
                        tint = Color.White.copy(alpha = if (canSave) 1f else 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize(spring(stiffness = 420f)),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Hero Contact Photo + "Add Photo" Pill Button (matching Screenshot 3)
                item(key = "photo_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF56578B))
                                .bounceClick {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = photoPreview
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = Color(0xFFE4E5F4),
                                    modifier = Modifier.size(92.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            modifier = Modifier.bounceClick {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFE5E5EA)
                        ) {
                            Text(
                                text = stringResource(
                                    if (photoPreview != null) R.string.contact_change_photo
                                    else R.string.contact_add_photo
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Identity Section: First Name, Last Name, Company (+ Job Title & Nickname)
                item(key = "identity_fields") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        EditorPlainField(
                            value = firstName,
                            placeholder = stringResource(R.string.contact_first_name),
                            onValueChange = { firstName = it }
                        )
                        EditorDivider()
                        EditorPlainField(
                            value = lastName,
                            placeholder = stringResource(R.string.contact_last_name),
                            onValueChange = { lastName = it }
                        )
                        EditorDivider()
                        EditorPlainField(
                            value = company,
                            placeholder = stringResource(R.string.contact_company),
                            onValueChange = { company = it }
                        )
                        EditorDivider()

                        AnimatedVisibility(
                            visible = showJobAndNickname,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                EditorPlainField(
                                    value = jobTitle,
                                    placeholder = stringResource(R.string.contact_job_title),
                                    onValueChange = { jobTitle = it }
                                )
                                EditorDivider()
                                EditorPlainField(
                                    value = nickname,
                                    placeholder = stringResource(R.string.contact_nickname),
                                    onValueChange = { nickname = it }
                                )
                                EditorDivider()
                            }
                        }

                        if (!showJobAndNickname) {
                            Spacer(modifier = Modifier.height(6.dp))
                            EditorAddActionRow(
                                label = "${stringResource(R.string.contact_job_title)} / ${stringResource(R.string.contact_nickname)}",
                                onClick = { showJobAndNickname = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Phones Section (Red '-' remove, Blue 'mobile >' label cycler, Green '+ Add phone')
                item(key = "phones_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        phones.forEachIndexed { index, phone ->
                            EditorLabeledRow(
                                label = phone.label,
                                value = phone.value,
                                placeholder = stringResource(R.string.contact_phone_label),
                                keyboardType = KeyboardType.Phone,
                                onCycleLabel = {
                                    val currIdx = phoneLabels.indexOfFirst { it.second == phone.type }.coerceAtLeast(0)
                                    val next = phoneLabels[(currIdx + 1) % phoneLabels.size]
                                    phones[index] = phone.copy(label = next.first, type = next.second)
                                },
                                onValueChange = { phones[index] = phone.copy(value = it) },
                                onRemove = {
                                    if (phones.size > 1) phones.removeAt(index)
                                    else phones[0] = phone.copy(value = "")
                                }
                            )
                            EditorDivider()
                        }
                        EditorAddActionRow(
                            label = stringResource(R.string.contact_add_phone),
                            onClick = {
                                phones.add(
                                    LabeledField("", "mobile", ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Emails Section
                item(key = "emails_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        emails.forEachIndexed { index, email ->
                            EditorLabeledRow(
                                label = email.label,
                                value = email.value,
                                placeholder = stringResource(R.string.contact_email_label),
                                keyboardType = KeyboardType.Email,
                                onCycleLabel = {
                                    val currIdx = emailLabels.indexOfFirst { it.second == email.type }.coerceAtLeast(0)
                                    val next = emailLabels[(currIdx + 1) % emailLabels.size]
                                    emails[index] = email.copy(label = next.first, type = next.second)
                                },
                                onValueChange = { emails[index] = email.copy(value = it) },
                                onRemove = { emails.removeAt(index) }
                            )
                            EditorDivider()
                        }
                        EditorAddActionRow(
                            label = stringResource(R.string.contact_add_email),
                            onClick = {
                                emails.add(
                                    LabeledField("", "home", ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Birthday Section
                item(key = "birthday_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        AnimatedVisibility(
                            visible = showBirthday,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                EditorRemovableSimpleRow(
                                    value = birthday,
                                    placeholder = stringResource(R.string.contact_birthday_label),
                                    keyboardType = KeyboardType.Number,
                                    onValueChange = { birthday = it },
                                    onRemove = {
                                        birthday = ""
                                        showBirthday = false
                                    }
                                )
                                EditorDivider()
                            }
                        }
                        if (!showBirthday) {
                            EditorAddActionRow(
                                label = stringResource(R.string.contact_add_birthday),
                                onClick = { showBirthday = true }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Addresses Section
                item(key = "addresses_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        addresses.forEachIndexed { index, addr ->
                            EditorLabeledRow(
                                label = addr.label,
                                value = addr.value,
                                placeholder = stringResource(R.string.contact_address_label),
                                keyboardType = KeyboardType.Text,
                                onCycleLabel = {
                                    val currIdx = addressLabels.indexOfFirst { it.second == addr.type }.coerceAtLeast(0)
                                    val next = addressLabels[(currIdx + 1) % addressLabels.size]
                                    addresses[index] = addr.copy(label = next.first, type = next.second)
                                },
                                onValueChange = { addresses[index] = addr.copy(value = it) },
                                onRemove = { addresses.removeAt(index) }
                            )
                            EditorDivider()
                        }
                        EditorAddActionRow(
                            label = stringResource(R.string.contact_add_address),
                            onClick = {
                                addresses.add(
                                    LabeledField("", "home", ContactsContract.CommonDataKinds.StructuredPostal.TYPE_HOME)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Websites Section
                item(key = "websites_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        websites.forEachIndexed { index, site ->
                            EditorRemovableSimpleRow(
                                value = site,
                                placeholder = stringResource(R.string.contact_website_label),
                                keyboardType = KeyboardType.Uri,
                                onValueChange = { websites[index] = it },
                                onRemove = { websites.removeAt(index) }
                            )
                            EditorDivider()
                        }
                        EditorAddActionRow(
                            label = stringResource(R.string.contact_add_website),
                            onClick = { websites.add("") }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Notes Section
                item(key = "note_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 40.dp)
                            .animateContentSize(spring(stiffness = 440f))
                    ) {
                        AnimatedVisibility(
                            visible = showNote,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                EditorRemovableSimpleRow(
                                    value = note,
                                    placeholder = stringResource(R.string.contact_note_label),
                                    keyboardType = KeyboardType.Text,
                                    singleLine = false,
                                    onValueChange = { note = it },
                                    onRemove = {
                                        note = ""
                                        showNote = false
                                    }
                                )
                                EditorDivider()
                            }
                        }
                        if (!showNote) {
                            EditorAddActionRow(
                                label = stringResource(R.string.contact_add_note),
                                onClick = { showNote = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPlainField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 16.sp,
                color = Color(0xFF8E8E93)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
            cursorBrush = SolidColor(HyperGreen),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EditorLabeledRow(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onCycleLabel: () -> Unit,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Red circular minus icon (matching Screenshot 3)
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(CallDeclineRed)
                .bounceClick(pressedScale = 0.85f, onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Tappable blue label selector (e.g. "mobile >")
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCycleLabel)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                color = HyperBlueCheck,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF8E8E93),
                modifier = Modifier.size(17.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 16.sp,
                    color = Color(0xFF8E8E93)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                cursorBrush = SolidColor(HyperGreen),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EditorRemovableSimpleRow(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(CallDeclineRed)
                .bounceClick(pressedScale = 0.85f, onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 16.sp,
                    color = Color(0xFF8E8E93)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                cursorBrush = SolidColor(HyperGreen),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EditorAddActionRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bounceClick(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Green circular '+' icon (matching Screenshot 3)
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(HyperGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            color = Color.White,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun EditorDivider() {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = Color.White.copy(alpha = 0.12f)
    )
}
