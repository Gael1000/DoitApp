# DOIT 📋

Aplicación Android de gestión de hábitos desarrollada como proyecto de TFG de Desarrollo de Aplicaciones Multiplataforma.

DOIT permite crear hábitos personalizados, organizar rutinas semanales, recibir recordatorios y compartir hábitos en grupo con otros usuarios.

---

# Funcionalidades principales

✅ Creación de hábitos personalizados  
✅ Sistema de grupos con código de invitación  
✅ Seguimiento de hábitos completados  
✅ Contador de días completados  
✅ Notificaciones locales programadas  
✅ Sistema de autenticación de usuarios  
✅ Filtros y búsqueda de hábitos  
✅ Perfil de usuario  
✅ Ranking de hábitos en grupos  

---

# Tecnologías utilizadas

- Kotlin
- Android Studio
- Firebase Authentication
- Firebase Firestore
- AlarmManager
- BroadcastReceiver
- Material Components

---

# Funcionamiento de la aplicación

La aplicación permite crear hábitos indicando:
- Nombre
- Descripción
- Días de la semana
- Hora
- Categoría

Los hábitos pueden ser personales o compartidos mediante grupos.  
Cada usuario tiene su propia cuenta y sus propios datos almacenados en Firebase.

Las notificaciones locales recuerdan al usuario cuándo debe realizar cada hábito.

---

# Sistema de grupos

Los usuarios pueden:
- Crear grupos
- Compartir hábitos
- Unirse mediante código de invitación
- Ver el ranking de miembros
- Consultar perfiles de otros usuarios

Cada miembro del grupo tiene su propia copia del hábito y su propio progreso.

---

# Base de datos

La aplicación utiliza Firebase Firestore como base de datos NoSQL.

Colecciones principales:
- usuarios
- habitos
- grupos
- completados
- categorias

---

# Capturas de la aplicación

Aquí se pueden añadir capturas de pantalla de:
- Pantalla principal
- Crear hábito
- Grupos
- Perfil
- Ranking de grupo

---

# Descarga

Las versiones APK de la aplicación estarán disponibles en la sección Releases del repositorio.

---
