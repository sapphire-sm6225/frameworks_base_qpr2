package com.android.sdk_parcelables

import org.objectweb.asm.ClassVisitor
import java.util.*

data class Ancestors(val superName: String? = null, val interfaces: Array<out String>? = null) {
    fun withSuperName(superName: String): Ancestors {
        return Ancestors(superName, this.interfaces)
    }

    fun withInterfaces(vararg interfaces: String): Ancestors {
        return Ancestors(this.superName, interfaces)
    }
}

/** A class that implements an ASM ClassVisitor that collects super class and
 * implemented interfaces for each class that it visits.
 */
class AncestorCollector(api: Int, dest: ClassVisitor?) : ClassVisitor(api, dest) {
    private val _ancestors = LinkedHashMap<String, Ancestors>()

    val ancestors: Map<String, Ancestors>
        get() = _ancestors

    override fun visit(version: Int, access: Int, name: String?, signature: String?,
                       superName: String?, interfaces: Array<out String>?) {
        if (name == null) {
            throw IllegalArgumentException("name required")
        }

        val old = _ancestors.put(name, Ancestors(superName, interfaces))
        if (old != null) {
            throw RuntimeException("class " + name + " already found")
        }

        super.visit(version, access, name, signature, superName, interfaces)
    }
}