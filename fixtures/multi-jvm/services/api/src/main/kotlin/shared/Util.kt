package shared

fun route(path: String, method: String): String {
    if (path.isEmpty()) return "root"
    if (method == "GET" && path.startsWith("/a")) return "a"
    return if (method == "POST") "post" else "other"
}
