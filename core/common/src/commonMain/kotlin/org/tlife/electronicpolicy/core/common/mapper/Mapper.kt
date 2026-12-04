package org.tlife.electronicpolicy.core.common.mapper

/** Dto -> Domain, Entity -> Domain. Kept as a fun interface so mappers can be lambdas in tests. */
fun interface Mapper<in I, out O> {
    fun map(input: I): O
}
