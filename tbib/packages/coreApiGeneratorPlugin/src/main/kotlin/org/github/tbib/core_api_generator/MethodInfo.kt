package org.github.tbib.core_api_generator

data class MethodInfo(
    val name: String,
    val rawParams: String,
    val returnType: String,
    val mappedReturnType: String,
    val requestClassName: String?,
    val passingArgs: String,
    val targetModelImports: List<String>,
    val mappingLambda: (String) -> String,
    val onCatchFunc: String? = null
)
