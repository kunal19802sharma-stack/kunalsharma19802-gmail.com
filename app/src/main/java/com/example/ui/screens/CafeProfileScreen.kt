package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.CafeProfileEntity
import com.example.ui.components.BlissTopBar
import com.example.ui.components.CafeLogoBadge
import com.example.ui.theme.PlumInkText

@Composable
fun CafeProfileScreen(
    profile: CafeProfileEntity,
    onSaveProfile: (CafeProfileEntity) -> Unit,
    onPickImage: (Uri, Boolean) -> Unit
) {
    var cafeName by remember(profile.cafeName) { mutableStateOf(profile.cafeName) }
    var ownerName by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var contact by remember(profile.contactNumber) { mutableStateOf(profile.contactNumber) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var openHrs by remember(profile.openingHours) { mutableStateOf(profile.openingHours) }
    var closeHrs by remember(profile.closingHours) { mutableStateOf(profile.closingHours) }
    var desc by remember(profile.description) { mutableStateOf(profile.description) }
    var upiId by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var gst by remember(profile.gstNumber) { mutableStateOf(profile.gstNumber) }
    var social by remember(profile.socialLinks) { mutableStateOf(profile.socialLinks) }
    var website by remember(profile.website) { mutableStateOf(profile.website) }
    var bizInfo by remember(profile.businessInfo) { mutableStateOf(profile.businessInfo) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) onPickImage(it, true) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) onPickImage(it, false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BlissTopBar("Cafe Profile", "Editable branding, UPI ID & business details")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().height(156.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!profile.coverUri.isNullOrBlank()) {
                            AsyncImage(model = Uri.parse(profile.coverUri), contentDescription = "Cover", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Image(painter = painterResource(R.drawable.img_bliss_hero), contentDescription = "Cafe Bliss Cover", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6FDF0F2)))))
                        Row(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            CafeLogoBadge(profile.logoUri, size = 58.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(cafeName.ifBlank { "Cafe Bliss" }, style = MaterialTheme.typography.headlineLarge, color = PlumInkText)
                                Text(desc.ifBlank { "Premium Bakery & Cafe" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Change Logo")
                    }
                    OutlinedButton(onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Cover Photo")
                    }
                }
            }
            item { OutlinedTextField(cafeName, { cafeName = it }, label = { Text("Cafe Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(ownerName, { ownerName = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(upiId, { upiId = it }, label = { Text("UPI ID (for QR Codes, e.g. cafebliss@upi)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(contact, { contact = it }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.weight(1f))
                }
            }
            item { OutlinedTextField(address, { address = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(openHrs, { openHrs = it }, label = { Text("Opening Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(closeHrs, { closeHrs = it }, label = { Text("Closing Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item { OutlinedTextField(desc, { desc = it }, label = { Text("Cafe Description") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(gst, { gst = it }, label = { Text("GST Number") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(website, { website = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item { OutlinedTextField(social, { social = it }, label = { Text("Social Media Links") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(bizInfo, { bizInfo = it }, label = { Text("Business Information") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Button(
                    onClick = {
                        onSaveProfile(
                            profile.copy(
                                cafeName = cafeName.ifBlank { "Cafe Bliss" }.trim(),
                                ownerName = ownerName.trim(),
                                contactNumber = contact.trim(),
                                email = email.trim(),
                                address = address.trim(),
                                openingHours = openHrs.trim(),
                                closingHours = closeHrs.trim(),
                                description = desc.trim(),
                                upiId = upiId.trim(),
                                gstNumber = gst.trim(),
                                website = website.trim(),
                                socialLinks = social.trim(),
                                businessInfo = bizInfo.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Save Cafe Profile") }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
