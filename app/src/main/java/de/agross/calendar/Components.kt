package de.agross.calendar

import androidx.compose.foundation.border

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*

val ink = Color(0xff103f3a)
val mint = Color(0xffcbf1df)
val peach = Color(0xffffb799)
val teal: Color @Composable get() = MaterialTheme.colorScheme.primary
val paper: Color @Composable get() = MaterialTheme.colorScheme.background
val muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

internal val lightPalette = lightColorScheme(
    primary = Color(0xff00695a), secondary = ink, secondaryContainer = mint,
    onSecondaryContainer = ink, primaryContainer = Color(0xffe1f1e9),
    background = Color(0xfff6f7f3), surface = Color(0xfff6f7f3),
    onSurface = ink, onBackground = ink, onSurfaceVariant = Color(0xff54706a),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xffe4ebe5),
    surfaceContainerHighest = Color.White
)

internal val darkPalette = darkColorScheme(
    primary = Color(0xff82ddc4), onPrimary = Color(0xff00382e),
    primaryContainer = Color(0xff153e35), onPrimaryContainer = mint,
    secondary = Color(0xffa4d3c7), onSecondary = ink,
    secondaryContainer = Color(0xff215449), onSecondaryContainer = mint,
    background = Color(0xff0c1412), onBackground = Color(0xffe1efe9),
    surface = Color(0xff0c1412), onSurface = Color(0xffe1efe9),
    surfaceVariant = Color(0xff293a35), onSurfaceVariant = Color(0xffb0c6be),
    surfaceContainerLowest = Color(0xff08100e), surfaceContainerLow = Color(0xff121e1b),
    surfaceContainer = Color(0xff192723), surfaceContainerHigh = Color(0xff20312c),
    surfaceContainerHighest = Color(0xff365047), outline = Color(0xff8da89f),
    outlineVariant = Color(0xff435952), surfaceTint = Color(0xff82ddc4)
)

@Composable fun CalendarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkPalette else lightPalette, content = content)
}

@Composable fun Heading(text: String) {
    Text(text,fontSize=28.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.8).sp,modifier=Modifier.padding(vertical=8.dp))
}
@Composable fun Caption(text: String) {
    Text(text.uppercase(),color=muted,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp,
        modifier=Modifier.padding(top=14.dp,bottom=3.dp))
}
@Composable fun Hint(text: String) {
    Text(text,color=teal,fontSize=14.sp,modifier=Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.primaryContainer,RoundedCornerShape(16.dp)).padding(16.dp))
}
@Composable fun Group(content: @Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(horizontal=14.dp),content=content)
}
@Composable fun Feed.calendarColor(id: String): Color = colors[id]?.let { Color(it) } ?: teal

@Composable fun CalendarMark(color: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Box(modifier.background(color, CircleShape).border(1.dp, Color.Gray.copy(alpha = 0.55f), CircleShape))
}

@Composable fun Line(name: String, value: String="", detail: String="", icon: ImageVector?=null,
                     calendarColor: Color?=null,
                     action:(()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().then(if(action!=null) Modifier.clickable(onClick=action) else Modifier)
        .heightIn(min=56.dp).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        if(calendarColor!=null) CalendarMark(calendarColor)
        if(icon!=null) Icon(icon,null,tint=teal)
        Column(Modifier.weight(1f)) {
            Text(name,fontWeight=FontWeight.SemiBold)
            if(detail.isNotEmpty()) Text(detail,fontSize=13.sp,lineHeight=18.sp,color=muted)
        }
        if(value.isNotEmpty()) Text(value,color=teal,fontSize=14.sp,fontWeight=FontWeight.Bold,modifier=Modifier.widthIn(max=140.dp))
        if(action!=null) Text("›",color=teal,fontSize=21.sp)
    }
}
@Composable fun Toggle(label: String, value: Boolean, help: String="", set:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().clickable { set(!value) }.padding(vertical=6.dp).heightIn(min=48.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end=8.dp)) {
            Text(label,fontWeight=FontWeight.SemiBold)
            if(help.isNotEmpty()) Text(help,color=muted,fontSize=13.sp,lineHeight=18.sp)
        }
        Switch(value,set)
    }
}
@Composable fun Action(label:String, enabled:Boolean=true, click:()->Unit) {
    Button(onClick=click,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)) { Text(label) }
}
@Composable fun Tabs(labels:List<String>, chosen:Int, choose:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh,RoundedCornerShape(16.dp)).padding(4.dp)) {
        labels.forEachIndexed { i,label ->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                .background(if(i==chosen) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
                .clickable { choose(i) }.heightIn(min=41.dp),contentAlignment=Alignment.Center) {
                Text(label,fontWeight=FontWeight.Bold,fontSize=13.sp,color=teal)
            }
        }
    }
}
@Composable fun Hero(tag:String,name:String,detail:String,icon:ImageVector,calendarColor:Color?=null,click:(()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ink)
        .then(if(click!=null) Modifier.clickable(onClick=click) else Modifier)
        .padding(20.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(calendarColor!=null) CalendarMark(calendarColor, Modifier.size(12.dp))
                Text(tag.uppercase(),color=mint,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Text(name,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
            Text(detail,color=mint,fontSize=14.sp)
        }
        Box(Modifier.size(64.dp).background(peach,CircleShape),contentAlignment=Alignment.Center) {
            Icon(icon,null,tint=ink,modifier=Modifier.size(32.dp))
        }
    }
}
@Composable fun Field(label:String,value:String,edit:(String)->Unit) {
    OutlinedTextField(value,edit,label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(16.dp))
}
@Composable fun <T> Choice(label:String,current:T,items:List<T>,format:(T)->String={it.toString()},set:(T)->Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Line(label,format(current)) { open=true }
        DropdownMenu(open,{open=false}) {
            items.forEach { v -> DropdownMenuItem(text={Text(format(v))},onClick={open=false;set(v)}) }
        }
    }
}
@Composable fun DateLine(label:String,value:Long,set:(Long)->Unit) {
    val context=LocalContext.current
    val d=value.local()
    Line(label,value.fmt("dd MMM yyyy")) {
        DatePickerDialog(context,{_,y,m,day->set(LocalDate.of(y,m+1,day).atTime(d.toLocalTime()).ms())},
            d.year,d.monthValue-1,d.dayOfMonth).show()
    }
}
@Composable fun ClockLine(label:String,minute:Int,set:(Int)->Unit) {
    val context=LocalContext.current
    Line(label,minute.timeText()) {
        TimePickerDialog(context,{_,h,m->set(h*60+m)},minute/60,minute%60,true).show()
    }
}
@Composable fun WhenEditor(label:String,t:Long,set:(Long)->Unit) {
    DateLine("$label date",t,set)
    ClockLine("$label time",t.local().toLocalTime().toSecondOfDay()/60) {
        set(t.local().toLocalDate().atStartOfDay().plusMinutes(it.toLong()).ms())
    }
}
@Composable fun Confirm(title:String,message:String,cancel:()->Unit,ok:()->Unit) {
    AlertDialog(onDismissRequest=cancel,title={Text(title)},text={Text(message)},
        dismissButton={TextButton(onClick=cancel){Text("Cancel")}},
        confirmButton={TextButton(onClick=ok){Text("Confirm")}})
}
