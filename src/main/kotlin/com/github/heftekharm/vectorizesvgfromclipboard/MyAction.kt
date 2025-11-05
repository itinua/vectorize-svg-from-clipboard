package com.github.heftekharm.vectorizesvgfromclipboard

import com.android.ide.common.vectordrawable.Svg2Vector
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.module.Module
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import com.intellij.ui.components.JBList
import org.jetbrains.android.facet.AndroidFacet
import java.awt.BorderLayout
import java.io.File
import java.io.FileOutputStream
import javax.swing.JComponent
import javax.swing.JPanel

class MyAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    override fun actionPerformed(e: AnActionEvent) {
        println("actionPerformed")
        val project: Project? = e.project
        val virtualFiles: Array<VirtualFile>? = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)

        println("actionPerformed Virtual Files: ${virtualFiles?.size}")
        println("actionPerformed Project ${project?.name}")
        println("actionPerformed Project ${project?.basePath}")


        if (project == null || virtualFiles == null || virtualFiles.isEmpty()) {
            return
        }

        val svgFiles = virtualFiles.filter { file ->
            file.extension.equals("svg", ignoreCase = true)
        }

        if (svgFiles.isEmpty()) {
            com.intellij.openapi.ui.Messages.showWarningDialog(
                project,
                "No SVG files selected",
                "Warning"
            )
            return
        }

        val modules = ModuleManager.getInstance(project).modules.toList()
            .filter { module ->
                AndroidFacet.getInstance(module) != null
            }
            .filter { module ->
                val name = module.name.lowercase()
                !name.endsWith(".androidtest") &&
                        !name.endsWith(".test") &&
                        !name.endsWith(".main") &&
                        !name.endsWith(".unittest") &&
                        !name.endsWith(".instrumentedtest")
            }


        val selectedModule = ModuleSelectionDialog(project, modules).showAndGetSelected() ?: return

        
        val androidFacet = AndroidFacet.getInstance(selectedModule)
        if (androidFacet == null) {
            com.intellij.openapi.ui.Messages.showErrorDialog(
                project,
                "Selected module does not have Android facet",
                "Error"
            )
            return
        }

        val moduleRoot = ModuleRootManager.getInstance(selectedModule).contentRoots.firstOrNull()
        if (moduleRoot == null) {
            com.intellij.openapi.ui.Messages.showErrorDialog(
                project,
                "Cannot find module root path",
                "Error"
            )
            return
        }

        val drawableDir = File(moduleRoot.path, "src/main/res/drawable")
        if (!drawableDir.exists()) {
            drawableDir.mkdirs()
        }

        val convertedFiles = mutableListOf<String>()
        val failedFiles = mutableListOf<String>()

        svgFiles.forEach { svgFile ->
            try {
                val outName = svgFile.name.replace("-", "_")
                    .replace(".svg", ".xml")
                    .lowercase()
                val outputFile = File(drawableDir, outName)
                
                FileOutputStream(outputFile).use { out ->
                    Svg2Vector.parseSvgToXml(
                        java.nio.file.Path.of(svgFile.path),
                        out
                    )
                }
                
                convertedFiles.add(svgFile.name)
                println("Converted ${svgFile.name} to ${outputFile.path}")
            } catch (e: Exception) {
                failedFiles.add("${svgFile.name}: ${e.message}")
                println("Failed to convert ${svgFile.name}: ${e.message}")
            }
        }

        val message = buildString {
            if (convertedFiles.isNotEmpty()) {
                append("Successfully converted ${convertedFiles.size} file(s):\n")
                convertedFiles.forEach { append("  • $it\n") }
            }
            if (failedFiles.isNotEmpty()) {
                if (convertedFiles.isNotEmpty()) append("\n")
                append("Failed to convert ${failedFiles.size} file(s):\n")
                failedFiles.forEach { append("  • $it\n") }
            }
        }

        com.intellij.openapi.ui.Messages.showMessageDialog(
            project,
            message,
            if (failedFiles.isEmpty()) "Success" else "Result",
            if (failedFiles.isEmpty())
                com.intellij.openapi.ui.Messages.getInformationIcon()
            else
                com.intellij.openapi.ui.Messages.getWarningIcon()
        )
    }



    override fun update(e: AnActionEvent) {

        val project: Project? = e.project
        val virtualFiles: Array<VirtualFile>? = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)

        println("update Virtual Files: ${virtualFiles?.size}")
        println("update Project ${project?.name}")
        println("update Project ${project?.basePath}")

        // The action is hidden by default
        e.presentation.isEnabledAndVisible = false

        // Check 1: Must be files in a project
        if (project == null || virtualFiles == null || virtualFiles.isEmpty()) {
            return
        }

        // Check 2: Check if at least one SVG file is selected
        val hasSvgFile = virtualFiles.any { file ->
            file.extension.equals("svg", ignoreCase = true)
        }

        if (hasSvgFile) {
            // At least one SVG file is selected, enable the action
            e.presentation.isEnabledAndVisible = true
            
            val svgCount = virtualFiles.count { it.extension.equals("svg", ignoreCase = true) }
            e.presentation.text = when (svgCount) {
                1 -> "Convert SVG to Vector Drawable"
                else -> "Convert $svgCount SVGs to Vector Drawables"
            }
        }
    }


    class ModuleSelectionDialog(
        project: Project,
        private val modules: List<Module>
    ) : DialogWrapper(project, true) {


        private val moduleList = JBList(modules)

        init {
            title = "Choose Module"
            init()

        }

        override fun createCenterPanel(): JComponent {
            val panel = JPanel(BorderLayout())
            panel.add(com.intellij.ui.ScrollPaneFactory.createScrollPane(moduleList), BorderLayout.CENTER)
            return panel
        }

        override fun getPreferredFocusedComponent() = moduleList


        fun showAndGetSelected(): Module? {
            return if (showAndGet()) moduleList.selectedValue else null
        }

    }


}

