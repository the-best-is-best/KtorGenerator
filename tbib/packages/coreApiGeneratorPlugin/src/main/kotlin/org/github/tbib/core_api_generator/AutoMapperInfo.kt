package org.github.tbib.core_api_generator

data class AutoMapperInfo(
    val responseClassName: String,
    val responseClassFqn: String,
    val targetClassName: String,
    val targetClassFqn: String,
    val useClassNameInMapperFunc: Boolean
) {
    val mapperFuncName: String = if (useClassNameInMapperFunc) "to$targetClassName" else "toTarget"
}
