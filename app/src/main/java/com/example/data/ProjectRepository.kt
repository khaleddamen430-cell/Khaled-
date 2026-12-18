package com.example.data

import com.example.model.VideoProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<VideoProject>> = projectDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveProject(project: VideoProject) {
        projectDao.upsert(ProjectEntity.fromDomain(project.copy(updatedAt = System.currentTimeMillis())))
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteById(projectId)
    }

    suspend fun getProject(projectId: String): VideoProject? =
        projectDao.getById(projectId)?.toDomain()
}
