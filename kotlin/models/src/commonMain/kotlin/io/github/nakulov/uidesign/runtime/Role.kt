package io.github.nakulov.uidesign.runtime

/** Роль открытой шкалы (docs/project/contracts/format.md, «Типы в коде»): в JSON — её [name]. */
public interface Role {

    /** Имя роли в JSON; `custom` занято величиной вне ролей. */
    public val name: String
}
