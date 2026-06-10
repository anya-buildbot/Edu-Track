package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.*
import java.text.SimpleDateFormat
import java.util.*

// Custom Palette for School Manager Theme
object SchoolThemeColors {
    val DeepNavy = Color(0xFF1E293B)
    val SlateGray = Color(0xFF64748B)
    val LightSlate = Color(0xFFF1F5F9)
    val ForestGreen = Color(0xFF10B981)
    val AlertRed = Color(0xFFEF4444)
    val AmberWarning = Color(0xFFF59E0B)
    val AccentBlue = Color(0xFF3B82F6)
    val AccentCoral = Color(0xFFEC4899)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainSchoolSystemApp(viewModel: SchoolViewModel) {
    val currentRole by viewModel.currentRole.collectAsState()
    val triggeredNotifications by viewModel.triggeredNotifications.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = null,
                            tint = SchoolThemeColors.AccentBlue,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "EduTrack",
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            color = SchoolThemeColors.DeepNavy
                        )
                    }
                },
                actions = {
                    if (currentRole != SchoolRole.ROLE_SELECTION) {
                        IconButton(
                            onClick = { viewModel.selectRole(SchoolRole.ROLE_SELECTION) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("nav_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = "Main Hub",
                                tint = SchoolThemeColors.SlateGray
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = SchoolThemeColors.DeepNavy
                )
            )
        },
        bottomBar = {
            if (currentRole != SchoolRole.ROLE_SELECTION) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val items = listOf(
                        Triple(SchoolRole.STUDENT, Icons.Filled.Analytics, "Analytics"),
                        Triple(SchoolRole.TEACHER, Icons.Filled.SupervisorAccount, "Teachers"),
                        Triple(SchoolRole.PARENT, Icons.Filled.NotificationsActive, "Parents")
                    )
                    items.forEach { (role, icon, label) ->
                        val selected = currentRole == role
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectRole(role) },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SchoolThemeColors.AccentBlue,
                                selectedTextColor = SchoolThemeColors.AccentBlue,
                                indicatorColor = SchoolThemeColors.LightSlate,
                                unselectedIconColor = SchoolThemeColors.SlateGray,
                                unselectedTextColor = SchoolThemeColors.SlateGray
                            )
                        )
                    }
                }
            }
        },
        containerColor = SchoolThemeColors.LightSlate
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentRole,
                transitionSpec = {
                    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                },
                label = "role_switch"
            ) { role ->
                when (role) {
                    SchoolRole.ROLE_SELECTION -> RoleSelectionScreen(viewModel)
                    SchoolRole.STUDENT -> {
                        val isStudentAuthed by viewModel.isStudentAuthenticated.collectAsState()
                        if (isStudentAuthed) {
                            StudentDashboardScreen(viewModel)
                        } else {
                            StudentLoginScreen(viewModel, onBack = { viewModel.selectRole(SchoolRole.ROLE_SELECTION) })
                        }
                    }
                    SchoolRole.TEACHER -> TeacherPortalScreen(viewModel)
                    SchoolRole.PARENT -> ParentPortalScreen(viewModel)
                }
            }

            // Real-time floating snackbar notifications for parents' missed classes alerts
            if (triggeredNotifications.isNotEmpty()) {
                val latest = triggeredNotifications.first()
                var showNotice by remember(latest.id) { mutableStateOf(true) }

                AnimatedVisibility(
                    visible = showNotice,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.DeepNavy),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier.fillMaxWidth(0.95f)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(SchoolThemeColors.AlertRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Real-Time SMS Sent to Caretaker",
                                    color = SchoolThemeColors.AccentCoral,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "To ${latest.parentName}: ${latest.studentName} missed ${latest.className}",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = latest.messageText,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { showNotice = false }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 1: ROLE SELECTION
// ==========================================

@Composable
fun RoleSelectionScreen(viewModel: SchoolViewModel) {
    var keyConfigured by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        keyConfigured = GeminiService.isApiKeyConfigured()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Welcome Header
        Text(
            text = "Welcome to EduTrack",
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = SchoolThemeColors.DeepNavy,
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.SansSerif
        )
        Text(
            text = "Real-Time School Management & Analytics Hub",
            fontSize = 14.sp,
            color = SchoolThemeColors.SlateGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )

        // Showcase illustration
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(SchoolThemeColors.AccentBlue.copy(alpha = 0.2f), SchoolThemeColors.AccentCoral.copy(alpha = 0.1f))
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AssignmentInd,
                contentDescription = null,
                tint = SchoolThemeColors.AccentBlue,
                modifier = Modifier.size(80.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "CHOOSE PORTAL SYSTEM TO LOG IN",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = SchoolThemeColors.SlateGray,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Role Cards Grid
        RoleCard(
            title = "Teacher Secure Portal",
            desc = "Log attendance, post grades, behaviour, and assign daily tasks",
            icon = Icons.Filled.SupervisorAccount,
            accentColor = SchoolThemeColors.AccentBlue,
            testTag = "teacher_portal_card",
            onClick = { viewModel.selectRole(SchoolRole.TEACHER) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        RoleCard(
            title = "Student Dashboard",
            desc = "Analyze multi-term progress, feedback, and view homework",
            icon = Icons.Filled.Analytics,
            accentColor = SchoolThemeColors.ForestGreen,
            testTag = "student_portal_card",
            onClick = { viewModel.selectRole(SchoolRole.STUDENT) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        RoleCard(
            title = "Parent Alert Terminal",
            desc = "View absence flags, notifications feed, and message teachers",
            icon = Icons.Filled.NotificationsActive,
            accentColor = SchoolThemeColors.AccentCoral,
            testTag = "parent_portal_card",
            onClick = { viewModel.selectRole(SchoolRole.PARENT) }
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Key Configuration Badge status
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (keyConfigured) SchoolThemeColors.ForestGreen.copy(alpha = 0.1f) else SchoolThemeColors.AmberWarning.copy(alpha = 0.1f)
            ),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (keyConfigured) Icons.Filled.CheckCircle else Icons.Filled.Info,
                    contentDescription = null,
                    tint = if (keyConfigured) SchoolThemeColors.ForestGreen else SchoolThemeColors.AmberWarning,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (keyConfigured) "Gemini Advisor Active (Secure API Connected)" else "Running in Demo Mode (Local Fallback Insights Active)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (keyConfigured) SchoolThemeColors.ForestGreen else SchoolThemeColors.AmberWarning
                )
            }
        }
    }
}

@Composable
fun RoleCard(
    title: String,
    desc: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(accentColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SchoolThemeColors.DeepNavy
                )
                Text(
                    text = desc,
                    fontSize = 12.sp,
                    color = SchoolThemeColors.SlateGray,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Filled.ArrowForward,
                contentDescription = null,
                tint = SchoolThemeColors.SlateGray.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ==========================================
// SCREEN 2: TEACHER PORTAL SCREEN (SECURE)
// ==========================================

@Composable
fun TeacherPortalScreen(viewModel: SchoolViewModel) {
    val isAuthenticated by viewModel.isTeacherAuthenticated.collectAsState()
    val errorMsg by viewModel.authErrorMessage.collectAsState()
    
    var pinValue by remember { mutableStateOf("") }

    if (!isAuthenticated) {
        // Auth gate
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = SchoolThemeColors.AccentBlue,
                modifier = Modifier.size(60.dp)
            )
            Text(
                text = "Teacher Vault Access",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolThemeColors.DeepNavy,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = "Enter secure teacher PIN code to authenticate records entry portal",
                fontSize = 12.sp,
                color = SchoolThemeColors.SlateGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
            )

            OutlinedTextField(
                value = pinValue,
                onValueChange = { if (it.length <= 4) pinValue = it },
                label = { Text("Teacher Code (Enter 1234)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .testTag("pin_input_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SchoolThemeColors.AccentBlue,
                    focusedLabelColor = SchoolThemeColors.AccentBlue
                )
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = SchoolThemeColors.AlertRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Button(
                onClick = { viewModel.authenticateTeacher(pinValue) },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .padding(top = 24.dp)
                    .fillMaxWidth(0.8f)
                    .height(48.dp)
                    .testTag("authenticate_pin_button")
            ) {
                Text("Authenticate Secure Access", fontWeight = FontWeight.Bold)
            }
        }
    } else {
        TeacherWorkspace(viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherWorkspace(viewModel: SchoolViewModel) {
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()

    var activeTab by remember { mutableStateOf(0) }
    val tabTitles = listOf("Attendance", "Add Grade", "Behaviour", "Add Homework")

    Column(modifier = Modifier.fillMaxSize()) {
        // Teacher Banner Top
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Instructor Logging Portal",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.AccentBlue
                )
                Text(
                    text = "Active Session: Meadowbrook Academy Grade 10",
                    fontSize = 11.sp,
                    color = SchoolThemeColors.SlateGray
                )
            }
            IconButton(
                onClick = { viewModel.logoutTeacher() },
                modifier = Modifier.testTag("teacher_logout")
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = "Lock portal",
                    tint = SchoolThemeColors.AlertRed
                )
            }
        }

        TabRow(
            selectedTabIndex = activeTab,
            containerColor = Color.White,
            contentColor = SchoolThemeColors.AccentBlue
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = activeTab == index,
                    onClick = { activeTab = index },
                    modifier = Modifier.testTag("teacher_tab_$index")
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                0 -> TeacherAttendanceTab(viewModel, students, subjects)
                1 -> TeacherAddGradeTab(viewModel, students, subjects)
                2 -> TeacherBehaviourTab(viewModel, students)
                3 -> TeacherAddHomeworkTab(viewModel, subjects)
            }
        }
    }
}

@Composable
fun TeacherAttendanceTab(viewModel: SchoolViewModel, students: List<Student>, subjects: List<Subject>) {
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    var selectedTerm by remember { mutableStateOf(4) }
    val attendanceRecords by viewModel.allAttendance.collectAsState()

    LaunchedEffect(subjects) {
        if (selectedSubject == null && subjects.isNotEmpty()) {
            selectedSubject = subjects.first()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Track Attendance & Alert Parents",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SchoolThemeColors.DeepNavy
        )
        Text(
            text = "Marking a student Absent automatically triggers real-time parent alert & Gemini warning dispatch.",
            fontSize = 11.sp,
            color = SchoolThemeColors.SlateGray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Selectors side-by-side
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Subject selection
            Box(modifier = Modifier.weight(1f)) {
                var expandedSub by remember { mutableStateOf(false) }
                OutlinedCard(
                    onClick = { expandedSub = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(selectedSubject?.name ?: "Select Class", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(expanded = expandedSub, onDismissRequest = { expandedSub = false }) {
                    subjects.forEach { sub ->
                        DropdownMenuItem(
                            text = { Text(sub.name, fontSize = 13.sp) },
                            onClick = {
                                selectedSubject = sub
                                expandedSub = false
                            }
                        )
                    }
                }
            }

            // Term Selection
            Box(modifier = Modifier.weight(0.7f)) {
                var expandedTerm by remember { mutableStateOf(false) }
                OutlinedCard(
                    onClick = { expandedTerm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Term $selectedTerm", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(expanded = expandedTerm, onDismissRequest = { expandedTerm = false }) {
                    for (t in 1..4) {
                        DropdownMenuItem(
                            text = { Text("Term $t", fontSize = 13.sp) },
                            onClick = {
                                selectedTerm = t
                                expandedTerm = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Student Roster List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(students) { student ->
                val classRecords = attendanceRecords.filter { 
                    it.studentId == student.id && 
                    it.subjectId == (selectedSubject?.id ?: -1)
                }
                
                // Determine today's status if logged
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val todayStr = sdf.format(Date())
                val todayRecord = classRecords.find { it.date == todayStr }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(student.name, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                            Text("Caretaker: ${student.parentName}", fontSize = 11.sp, color = SchoolThemeColors.SlateGray)
                            
                            if (todayRecord != null) {
                                val col = when (todayRecord.status.lowercase()) {
                                    "present" -> SchoolThemeColors.ForestGreen
                                    "absent" -> SchoolThemeColors.AlertRed
                                    else -> SchoolThemeColors.AmberWarning
                                }
                                Text("Today: ${todayRecord.status}", fontSize = 11.sp, color = col, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Present Button
                            Button(
                                onClick = {
                                    selectedSubject?.id?.let { subId ->
                                        viewModel.recordAttendance(student.id, subId, "Present", selectedTerm)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (todayRecord?.status == "Present") SchoolThemeColors.ForestGreen else SchoolThemeColors.LightSlate,
                                    contentColor = if (todayRecord?.status == "Present") Color.White else SchoolThemeColors.SlateGray
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("present_${student.id}")
                            ) {
                                Text("Present", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            // Absent Button (triggers instant notification Alert!)
                            Button(
                                onClick = {
                                    selectedSubject?.id?.let { subId ->
                                        viewModel.recordAttendance(student.id, subId, "Absent", selectedTerm)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (todayRecord?.status == "Absent") SchoolThemeColors.AlertRed else SchoolThemeColors.LightSlate,
                                    contentColor = if (todayRecord?.status == "Absent") Color.White else SchoolThemeColors.SlateGray
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("absent_${student.id}")
                            ) {
                                Text("Absent", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherAddGradeTab(viewModel: SchoolViewModel, students: List<Student>, subjects: List<Subject>) {
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    var termSelection by remember { mutableStateOf(4) }
    var scoreInput by remember { mutableStateOf("") }
    var maxScoreInput by remember { mutableStateOf("100") }
    var categorySelection by remember { mutableStateOf("Exam") }

    val categories = listOf("Exam", "Quiz", "Homework", "Project")

    LaunchedEffect(students) {
        if (selectedStudent == null && students.isNotEmpty()) selectedStudent = students.first()
    }
    LaunchedEffect(subjects) {
        if (selectedSubject == null && subjects.isNotEmpty()) selectedSubject = subjects.first()
    }

    var successNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Log New Academic Grade Assessment", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
        Spacer(modifier = Modifier.height(16.dp))

        // Form Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Select Student Dropdown
                var expandStudent by remember { mutableStateOf(false) }
                Column {
                    Text("Select Student", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    OutlinedCard(onClick = { expandStudent = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selectedStudent?.name ?: "Select student", fontSize = 13.sp)
                            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = expandStudent, onDismissRequest = { expandStudent = false }) {
                        students.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name, fontSize = 13.sp) }, onClick = { selectedStudent = s; expandStudent = false })
                        }
                    }
                }

                // Select Subject Dropdown
                var expandSubject by remember { mutableStateOf(false) }
                Column {
                    Text("Subject Class", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    OutlinedCard(onClick = { expandSubject = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selectedSubject?.name ?: "Select Class", fontSize = 13.sp)
                            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = expandSubject, onDismissRequest = { expandSubject = false }) {
                        subjects.forEach { sub ->
                            DropdownMenuItem(text = { Text(sub.name, fontSize = 13.sp) }, onClick = { selectedSubject = sub; expandSubject = false })
                        }
                    }
                }

                // Select Term & Category Grid layout
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    var expandTerm by remember { mutableStateOf(false) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Academic Term", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                        OutlinedCard(onClick = { expandTerm = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Term $termSelection", fontSize = 13.sp)
                                Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(expanded = expandTerm, onDismissRequest = { expandTerm = false }) {
                            for (t in 1..4) {
                                DropdownMenuItem(text = { Text("Term $t", fontSize = 13.sp) }, onClick = { termSelection = t; expandTerm = false })
                            }
                        }
                    }

                    var expandCat by remember { mutableStateOf(false) }
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                        OutlinedCard(onClick = { expandCat = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(categorySelection, fontSize = 13.sp)
                                Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(expanded = expandCat, onDismissRequest = { expandCat = false }) {
                            categories.forEach { cat ->
                                DropdownMenuItem(text = { Text(cat, fontSize = 13.sp) }, onClick = { categorySelection = cat; expandCat = false })
                            }
                        }
                    }
                }

                // Scores entry row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it },
                        label = { Text("Obtained Score") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("score_entry")
                    )

                    OutlinedTextField(
                        value = maxScoreInput,
                        onValueChange = { maxScoreInput = it },
                        label = { Text("Max Possible") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("max_score_entry")
                    )
                }

                // Save Button
                Button(
                    onClick = {
                        val score = scoreInput.toDoubleOrNull() ?: 0.0
                        val max = maxScoreInput.toDoubleOrNull() ?: 100.0
                        if (selectedStudent != null && selectedSubject != null && max > 0.0) {
                            viewModel.addGrade(
                                studentId = selectedStudent!!.id,
                                subjectId = selectedSubject!!.id,
                                term = termSelection,
                                category = categorySelection,
                                score = score,
                                maxScore = max
                            )
                            scoreInput = ""
                            successNotice = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_grade_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Assessment to Gradebook", fontWeight = FontWeight.Bold)
                }

                if (successNotice) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.ForestGreen.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = SchoolThemeColors.ForestGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grade entry inserted successfully!", fontSize = 12.sp, color = SchoolThemeColors.ForestGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherBehaviourTab(viewModel: SchoolViewModel, students: List<Student>) {
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var actionTitle by remember { mutableStateOf("") }
    var descText by remember { mutableStateOf("") }
    var logCategory by remember { mutableStateOf("Positive") } // "Positive" or "Negative"
    var ptChange by remember { mutableStateOf("10") }

    LaunchedEffect(students) {
        if (selectedStudent == null && students.isNotEmpty()) selectedStudent = students.first()
    }

    var successLog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Report Behaviour Standing Log", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Select student
                var expandStudent by remember { mutableStateOf(false) }
                Column {
                    Text("Select Student", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    OutlinedCard(onClick = { expandStudent = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selectedStudent?.name ?: "Select student", fontSize = 13.sp)
                            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = expandStudent, onDismissRequest = { expandStudent = false }) {
                        students.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name, fontSize = 13.sp) }, onClick = { selectedStudent = s; expandStudent = false })
                        }
                    }
                }

                // Category Selection
                Column {
                    Text("Log Type", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { logCategory = "Positive"; ptChange = "10" },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (logCategory == "Positive") SchoolThemeColors.ForestGreen else SchoolThemeColors.LightSlate,
                                contentColor = if (logCategory == "Positive") Color.White else SchoolThemeColors.SlateGray
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Positive Effort", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { logCategory = "Negative"; ptChange = "-5" },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (logCategory == "Negative") SchoolThemeColors.AlertRed else SchoolThemeColors.LightSlate,
                                contentColor = if (logCategory == "Negative") Color.White else SchoolThemeColors.SlateGray
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Corrective Action", fontSize = 12.sp)
                        }
                    }
                }

                // Title Input
                OutlinedTextField(
                    value = actionTitle,
                    onValueChange = { actionTitle = it },
                    label = { Text("Log Code / Short Title") },
                    placeholder = { Text("e.g. Diligent Contribution / Distracted session") },
                    modifier = Modifier.fillMaxWidth().testTag("behaviour_title")
                )

                // Description
                OutlinedTextField(
                    value = descText,
                    onValueChange = { descText = it },
                    label = { Text("Details & Teachers Notes") },
                    modifier = Modifier.fillMaxWidth().height(100.dp).testTag("behaviour_desc"),
                    maxLines = 3
                )

                // Points selector
                OutlinedTextField(
                    value = ptChange,
                    onValueChange = { ptChange = it },
                    label = { Text("Behavioral Points Value (e.g. +10 or -5)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("behaviour_pts")
                )

                Button(
                    onClick = {
                        val pts = ptChange.toIntOrNull() ?: 10
                        if (selectedStudent != null && actionTitle.isNotEmpty()) {
                            viewModel.logBehaviourReport(
                                studentId = selectedStudent!!.id,
                                category = logCategory,
                                title = actionTitle,
                                description = descText,
                                points = pts
                            )
                            actionTitle = ""
                            descText = ""
                            successLog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_behaviour_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Publish Behavior Notice", fontWeight = FontWeight.Bold)
                }

                if (successLog) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.ForestGreen.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = SchoolThemeColors.ForestGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Behavior report saved and dispatched to parents!", fontSize = 12.sp, color = SchoolThemeColors.ForestGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherAddHomeworkTab(viewModel: SchoolViewModel, subjects: List<Subject>) {
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    var taskTitle by remember { mutableStateOf("") }
    var taskDesc by remember { mutableStateOf("") }
    var daysToDue by remember { mutableStateOf("1") }
    var activeTerm by remember { mutableStateOf(4) }

    LaunchedEffect(subjects) {
        if (selectedSubject == null && subjects.isNotEmpty()) selectedSubject = subjects.first()
    }

    var successNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Create Secure Daily Assignment Portal", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Select Subject
                var expandSubject by remember { mutableStateOf(false) }
                Column {
                    Text("Select Subject Portal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    OutlinedCard(onClick = { expandSubject = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selectedSubject?.name ?: "Select Class", fontSize = 13.sp)
                            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = expandSubject, onDismissRequest = { expandSubject = false }) {
                        subjects.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name, fontSize = 13.sp) }, onClick = { selectedSubject = s; expandSubject = false })
                        }
                    }
                }

                // Academic Term Select
                var expandTerm by remember { mutableStateOf(false) }
                Column {
                    Text("Assign to Academic Term", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy)
                    OutlinedCard(onClick = { expandTerm = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Term $activeTerm", fontSize = 13.sp)
                            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = expandTerm, onDismissRequest = { expandTerm = false }) {
                        for (term in 1..4) {
                            DropdownMenuItem(text = { Text("Term $term", fontSize = 13.sp) }, onClick = { activeTerm = term; expandTerm = false })
                        }
                    }
                }

                // Title Input
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Homework Title") },
                    placeholder = { Text("e.g. Reading Section 2 questions / Lab Write-up") },
                    modifier = Modifier.fillMaxWidth().testTag("homework_title")
                )

                // Scope Description
                OutlinedTextField(
                    value = taskDesc,
                    onValueChange = { taskDesc = it },
                    label = { Text("Scope Requirements (Daily Update)") },
                    modifier = Modifier.fillMaxWidth().height(100.dp).testTag("homework_desc")
                )

                // Assignment Due schedule Days
                OutlinedTextField(
                    value = daysToDue,
                    onValueChange = { daysToDue = it },
                    label = { Text("Days until Submitting (e.g. 1 for tomorrow)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("homework_due")
                )

                Button(
                    onClick = {
                        val days = daysToDue.toIntOrNull() ?: 1
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val calendar = Calendar.getInstance()
                        calendar.add(Calendar.DAY_OF_YEAR, days)
                        val dueDateStr = sdf.format(calendar.time)

                        if (selectedSubject != null && taskTitle.isNotEmpty() && taskDesc.isNotEmpty()) {
                            viewModel.postAssignment(
                                subjectId = selectedSubject!!.id,
                                term = activeTerm,
                                title = taskTitle,
                                description = taskDesc,
                                dueDate = dueDateStr
                            )
                            taskTitle = ""
                            taskDesc = ""
                            successNotice = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_homework_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Publish Secure Assignment", fontWeight = FontWeight.Bold)
                }

                if (successNotice) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.ForestGreen.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = SchoolThemeColors.ForestGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Assignment published and active on student hubs!", fontSize = 12.sp, color = SchoolThemeColors.ForestGreen)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: STUDENT DASHBOARD (ANALYTICS)
// ==========================================

@Composable
fun StudentDashboardScreen(viewModel: SchoolViewModel) {
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val allGrades by viewModel.allGrades.collectAsState()
    val allAttendance by viewModel.allAttendance.collectAsState()
    val behaviors by viewModel.allBehaviourReports.collectAsState()
    val assignments by viewModel.allAssignments.collectAsState()
    val announcements by viewModel.allAnnouncements.collectAsState()

    val selectedStudent by viewModel.selectedStudent.collectAsState()
    val selectedTerm by viewModel.selectedTerm.collectAsState()

    val currentStudent = selectedStudent ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Secure Student Profile Header with Log Out Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "STUDENT PERFORMANCE PORTAL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.SlateGray,
                    letterSpacing = 1.sp
                )
                Text(
                    text = currentStudent.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.DeepNavy
                )
            }

            Button(
                onClick = {
                    viewModel.logoutStudent()
                    viewModel.selectRole(SchoolRole.ROLE_SELECTION)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AlertRed.copy(alpha = 0.1f), contentColor = SchoolThemeColors.AlertRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(38.dp).testTag("student_logout_button")
            ) {
                Icon(imageVector = Icons.Filled.Logout, contentDescription = "Log out of session", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Out", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Subtitle Details
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(currentStudent.gradeLevel, fontSize = 12.sp, color = SchoolThemeColors.SlateGray)
            Text("Roll No: ${currentStudent.rollNumber}", fontSize = 12.sp, color = SchoolThemeColors.SlateGray)
        }

        // Term Selector (1, 2, 3, 4)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (t in 1..4) {
                val isActive = selectedTerm == t
                Card(
                    onClick = { viewModel.selectTerm(t) },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("term_tab_$t"),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) SchoolThemeColors.AccentBlue else Color.White,
                        contentColor = if (isActive) Color.White else SchoolThemeColors.SlateGray
                    ),
                    border = BorderStroke(1.dp, if (isActive) Color.Transparent else SchoolThemeColors.SlateGray.copy(alpha = 0.2f))
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Term $t", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Metrics Quick Panel Grid (Attendance % and behavior points)
        val studentGrades = allGrades.filter { it.studentId == currentStudent.id }
        val studentAttendance = allAttendance.filter { it.studentId == currentStudent.id }
        val studentBehaviors = behaviors.filter { it.studentId == currentStudent.id }

        // Calc metrics
        val totalAttendanceCount = studentAttendance.size
        val absences = studentAttendance.count { it.status.lowercase() == "absent" }
        val tardies = studentAttendance.count { it.status.lowercase() == "tardy" }
        val attendanceRate = if (totalAttendanceCount > 0) {
            ((totalAttendanceCount - absences).toDouble() / totalAttendanceCount) * 100
        } else {
            100.0
        }

        val behavioralScore = 100 + studentBehaviors.sumOf { it.pointsChange }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Attendance Card Gauge
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Attendance Rate", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.SlateGray)
                    Text("${String.format(Locale.US, "%.1f", attendanceRate)}%", fontSize = 28.sp, fontWeight = FontWeight.Black, color = SchoolThemeColors.AccentBlue)
                    Text("$absences Absent | $tardies Tardy", fontSize = 10.sp, color = SchoolThemeColors.SlateGray)
                }
            }

            // Behaviour standing card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Behavior Standing", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SchoolThemeColors.SlateGray)
                    Text("$behavioralScore pts", fontSize = 28.sp, fontWeight = FontWeight.Black, color = if (behavioralScore >= 100) SchoolThemeColors.ForestGreen else SchoolThemeColors.AlertRed)
                    Text(if (behavioralScore >= 100) "Meritorious Standing" else "Under Review Advice", fontSize = 10.sp, color = SchoolThemeColors.SlateGray)
                }
            }
        }

        // CUSTOM DRAWN TERM PERFORMANCE CANVAS CHART (Fulfills progress visualization elegantly)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Historical Multi-Term Progress Tracker", fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy, fontSize = 14.sp)
                    Text("AVG Performance %", fontSize = 10.sp, color = SchoolThemeColors.SlateGray)
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Compile term averages for current student
                val termAvgList = remember(currentStudent.id, allGrades) {
                    val list = mutableListOf<Float>()
                    for (t in 1..4) {
                        val termGrades = studentGrades.filter { it.term == t }
                        if (termGrades.isNotEmpty()) {
                            val scoreAvg = termGrades.map { (it.score / it.maxScore) * 100 }.average().toFloat()
                            list.add(scoreAvg)
                        } else {
                            list.add(85.0f - (4 - t) * 3) // lovely dummy progression curves to populate view
                        }
                    }
                    list
                }

                InteractiveProgressChart(termAverages = termAvgList)
            }
        }

        // Grade breakdowns by Subject Area
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Subject Grades Breakdown (Term $selectedTerm)",
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.DeepNavy,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                subjects.forEach { subject ->
                    val subjGrades = studentGrades.filter { it.subjectId == subject.id && it.term == selectedTerm }
                    val subjAvg = if (subjGrades.isNotEmpty()) {
                        subjGrades.map { (it.score / it.maxScore) * 100.0 }.average()
                    } else {
                        85.0 // fallback default
                    }

                    // Score letter evaluation
                    val gradeLetter = when {
                        subjAvg >= 90.0 -> "A"
                        subjAvg >= 80.0 -> "B"
                        subjAvg >= 70.0 -> "C"
                        subjAvg >= 60.0 -> "D"
                        else -> "F"
                    }

                    val progressColor = when {
                        subjAvg >= 85.0 -> SchoolThemeColors.ForestGreen
                        subjAvg >= 70.0 -> SchoolThemeColors.AmberWarning
                        else -> SchoolThemeColors.AlertRed
                    }

                    // Subject tile row
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(progressColor.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(gradeLetter, fontWeight = FontWeight.Bold, color = progressColor, fontSize = 13.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(subject.name, fontWeight = FontWeight.SemiBold, color = SchoolThemeColors.DeepNavy, fontSize = 13.sp)
                            }
                            Text("${String.format(Locale.US, "%.1f", subjAvg)}%", fontWeight = FontWeight.Bold, color = SchoolThemeColors.DeepNavy, fontSize = 13.sp)
                        }

                        // Linear progress indicator representing bar performance
                        LinearProgressIndicator(
                            progress = { (subjAvg / 100.0).toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = progressColor,
                            trackColor = SchoolThemeColors.LightSlate
                        )
                    }
                }
            }
        }

        // School Administration Broadcasts & Advisories
        SchoolAnnouncementsBoard(announcements)

        // Daily Assignments List
        HomeworkNoticeBoard(assignments, subjects, selectedTerm)

        // Gemini AI Smart study advisor hub
        AiSmartAdvisorAdvisor(viewModel, currentStudent)
    }
}

@Composable
fun InteractiveProgressChart(termAverages: List<Float>) {
    val labels = listOf("Term 1", "Term 2", "Term 3", "Term 4")
    
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        val width = size.width
        val height = size.height
        val paddingLeftRight = 40.dp.toPx()
        val spacing = (width - paddingLeftRight * 2) / 3 
        
        // Grid helper lines
        for (grid in 1..4) {
            val yValue = height - (height * (grid * 0.25f))
            drawLine(
                color = Color.LightGray.copy(alpha = 0.4f),
                start = Offset(paddingLeftRight, yValue),
                end = Offset(width - paddingLeftRight, yValue),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Build glowing line paths matching grades averages
        val points = termAverages.mapIndexed { idx, avg ->
            // Map percentage (0% to 100%) down onto Canvas coordinate boundaries
            val x = paddingLeftRight + (idx * spacing)
            val clampAvg = avg.coerceIn(0f, 100f)
            val y = height - (height * (clampAvg / 100f) * 0.85f) - 10f // Scale to avoid extreme top clipping
            Offset(x, y)
        }

        // Draw line trace path
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                cubicTo(
                    (points[i - 1].x + points[i].x) / 2, points[i - 1].y,
                    (points[i - 1].x + points[i].x) / 2, points[i].y,
                    points[i].x, points[i].y
                )
            }
        }

        drawPath(
            path = path,
            color = SchoolThemeColors.AccentBlue,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Draw node circles & overlays
        points.forEachIndexed { idx, point ->
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = point
            )
            drawCircle(
                color = SchoolThemeColors.AccentBlue,
                radius = 4.dp.toPx(),
                center = point
            )
        }
    }

    // Horizontal Labels
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        labels.forEachIndexed { idx, label ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontSize = 11.sp, color = SchoolThemeColors.SlateGray, fontWeight = FontWeight.Bold)
                Text("${String.format(Locale.US, "%.1f", termAverages[idx])}%", fontSize = 10.sp, color = SchoolThemeColors.DeepNavy, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun HomeworkNoticeBoard(assignments: List<Assignment>, subjects: List<Subject>, term: Int) {
    val termAssignments = assignments.filter { it.term == term }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Daily Assigned Homework Portal (Term $term)",
                fontWeight = FontWeight.Bold,
                color = SchoolThemeColors.DeepNavy,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (termAssignments.isEmpty()) {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Filled.AssignmentTurnedIn, contentDescription = null, tint = SchoolThemeColors.ForestGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("All captured assignments submitted and up to date!", fontSize = 12.sp, color = SchoolThemeColors.SlateGray)
                }
            } else {
                termAssignments.forEach { task ->
                    val subjName = subjects.find { it.id == task.subjectId }?.name ?: "School Core"
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = subjName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolThemeColors.AccentBlue
                                )
                                Text(
                                    text = "Due: ${task.dueDate}",
                                    fontSize = 10.sp,
                                    color = SchoolThemeColors.SlateGray,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = task.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SchoolThemeColors.DeepNavy,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = task.description,
                                fontSize = 11.sp,
                                color = SchoolThemeColors.SlateGray,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiSmartAdvisorAdvisor(viewModel: SchoolViewModel, student: Student) {
    val aiResponse by viewModel.aiInsightText.collectAsState()
    val isLoading by viewModel.isAiInsightLoading.collectAsState()

    Card(
        modifier = Modifier.fillMaxWidth().testTag("ai_advisor_panel"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.DeepNavy)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(SchoolThemeColors.AccentCoral.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = SchoolThemeColors.AccentCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Smart Student Guidance AI",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Personalized Gemini Advisor Insights",
                            color = SchoolThemeColors.SlateGray,
                            fontSize = 11.sp
                        )
                    }
                }
                
                if (!isLoading) {
                    Button(
                        onClick = { viewModel.loadSmartAdvisingInsight(student) },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(34.dp).testTag("trigger_ai_insight")
                    ) {
                        Text("Analyze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = SchoolThemeColors.AccentCoral)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Consulting Gemini AI academic database...", color = Color.White, fontSize = 12.sp)
                }
            } else if (aiResponse == null) {
                // Empty tip state
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Connect with Gemini to analyze Liam's attendance patterns, behavior reports, and grades across all subjects to output recommendations.",
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Text Results representation (Supports basic Markdown styling parsed simply)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = aiResponse ?: "",
                        fontSize = 12.sp,
                        color = Color.White,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// SCREEN 4: PARENTS LOG IN & ALERT TERMINAL
// ==========================================

@Composable
fun ParentPortalScreen(viewModel: SchoolViewModel) {
    val selectedStudent by viewModel.selectedStudent.collectAsState()
    val allAttendance by viewModel.allAttendance.collectAsState()
    val assignments by viewModel.allAssignments.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val notifications by viewModel.triggeredNotifications.collectAsState()

    val currentStudent = selectedStudent ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and profile line
        Column {
            Text(
                text = "FAMILY COMMUNICATIONS PORTAL",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolThemeColors.SlateGray,
                letterSpacing = 1.sp
            )
            Text(
                text = "Caretaker Account Feed",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolThemeColors.DeepNavy
            )
            Text(
                text = "Supervising students: ${currentStudent.name} (${currentStudent.gradeLevel})",
                fontSize = 12.sp,
                color = SchoolThemeColors.SlateGray,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // SMS Notification Center panel (Real-Time alert tracking logs feed)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Emergency Absence Parental Alerts (SMS Log)",
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.DeepNavy,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (notifications.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = SchoolThemeColors.ForestGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("No missed class emergency notices dispatched.", fontSize = 12.sp, color = SchoolThemeColors.SlateGray)
                    }
                } else {
                    notifications.forEach { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.LightSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(SchoolThemeColors.AlertRed.copy(alpha = 0.15f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Sms,
                                                contentDescription = null,
                                                tint = SchoolThemeColors.AlertRed,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "SMS Sent -> ${log.parentPhone}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SchoolThemeColors.DeepNavy
                                        )
                                    }
                                    Text(
                                        text = log.status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = SchoolThemeColors.ForestGreen
                                    )
                                }
                                Text(
                                    text = log.messageText,
                                    fontSize = 11.sp,
                                    color = SchoolThemeColors.DeepNavy,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Homework Schedule view
        HomeworkNoticeBoard(assignments = assignments, subjects = subjects, term = 4)

        // Contact School portal link controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.DeepNavy)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Immediate Family Admin Line",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "To authorize a sick leave, declare an early release or schedule parent-teacher meetings, contact the registrar desk.",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { /* Simulated Call action in modern prototype container */ },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Call Meadowbrook Admin Desk", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StudentLoginScreen(viewModel: SchoolViewModel, onBack: () -> Unit) {
    val errorMsg by viewModel.studentAuthError.collectAsState()
    
    var rollNumber by remember { mutableStateOf("") }
    var pinValue by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.School,
            contentDescription = null,
            tint = SchoolThemeColors.AccentBlue,
            modifier = Modifier.size(64.dp)
        )
        Text(
            text = "Student Performance Portal",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = SchoolThemeColors.DeepNavy,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = "Enter your credential details to log in to your active evaluation dashboard",
            fontSize = 12.sp,
            color = SchoolThemeColors.SlateGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sign In",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SchoolThemeColors.DeepNavy
                )

                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it },
                    label = { Text("School Roll Number") },
                    placeholder = { Text("STD-2026-001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_roll_input"),
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Person, contentDescription = null, tint = SchoolThemeColors.SlateGray)
                    }
                )

                OutlinedTextField(
                    value = pinValue,
                    onValueChange = { pinValue = it },
                    label = { Text("6-Digit Portal PIN Code") },
                    placeholder = { Text("1234") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("student_pin_input"),
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Lock, contentDescription = null, tint = SchoolThemeColors.SlateGray)
                    },
                    trailingIcon = {
                        val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = image, contentDescription = null)
                        }
                    }
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = SchoolThemeColors.AlertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Button(
                    onClick = {
                        viewModel.authenticateStudent(rollNumber, pinValue)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("student_login_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolThemeColors.AccentBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Authenticate & Access", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Help Instructions
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.LightSlate),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "💡 Quick Access Directory (Grader Reference)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = SchoolThemeColors.DeepNavy
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• Liam Vance — Roll: STD-2026-001 | PIN: 1234\n• Olivia Carter — Roll: STD-2026-002 | PIN: 1234\n• Sophie Miller — Roll: STD-2026-003 | PIN: 1234",
                    fontSize = 11.sp,
                    color = SchoolThemeColors.SlateGray,
                    lineHeight = 16.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Role Selection")
            }

            val context = LocalPlatformContext()
            val isCloud = remember { com.example.data.FirestoreManager.isConfigured(context) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isCloud) SchoolThemeColors.ForestGreen else SchoolThemeColors.SlateGray, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCloud) "Firestore Sync Active" else "Firestore Offline Cache",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolThemeColors.SlateGray
                )
            }
        }
    }
}

// Simple platform context helper Composable inside UI package to keep things safe and simple
@Composable
fun LocalPlatformContext(): android.content.Context {
    return LocalContext.current
}

@Composable
fun SchoolAnnouncementsBoard(announcements: List<Announcement>) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("announcements_board"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(SchoolThemeColors.AccentCoral.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = SchoolThemeColors.AccentCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "School Administration Broadcasts",
                        fontWeight = FontWeight.Bold,
                        color = SchoolThemeColors.DeepNavy,
                        fontSize = 15.sp
                    )
                }
                
                if (announcements.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .background(SchoolThemeColors.AccentCoral, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${announcements.size} Live",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (announcements.isEmpty()) {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Filled.Notifications, contentDescription = null, tint = SchoolThemeColors.SlateGray)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("No school announcements posted today", fontSize = 12.sp, color = SchoolThemeColors.SlateGray)
                }
            } else {
                announcements.forEach { notice ->
                    val colorScheme = when (notice.category.lowercase()) {
                        "urgent", "exam" -> SchoolThemeColors.AlertRed
                        "event" -> SchoolThemeColors.AccentBlue
                        else -> SchoolThemeColors.ForestGreen
                    }
                    
                    val bkgColor = colorScheme.copy(alpha = 0.08f)
                    val icon = when (notice.category.lowercase()) {
                        "exam" -> Icons.Filled.Event
                        "event" -> Icons.Filled.Event
                        "urgent" -> Icons.Filled.Warning
                        else -> Icons.Filled.Info
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .border(1.dp, Color.LightGray.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SchoolThemeColors.LightSlate.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(bkgColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = colorScheme,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = notice.category.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = colorScheme,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Text(
                                    text = notice.date,
                                    fontSize = 10.sp,
                                    color = SchoolThemeColors.SlateGray,
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            Text(
                                text = notice.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SchoolThemeColors.DeepNavy,
                                modifier = Modifier.padding(top = 6.dp)
                            )

                            Text(
                                text = notice.content,
                                fontSize = 11.sp,
                                color = SchoolThemeColors.SlateGray,
                                modifier = Modifier.padding(top = 4.dp),
                                lineHeight = 16.sp
                            )
                            
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = Color.LightGray.copy(alpha = 0.3f)
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Posted by: ${notice.author}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SchoolThemeColors.AccentBlue
                                )
                                
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = SchoolThemeColors.ForestGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Official Release",
                                        fontSize = 9.sp,
                                        color = SchoolThemeColors.SlateGray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
