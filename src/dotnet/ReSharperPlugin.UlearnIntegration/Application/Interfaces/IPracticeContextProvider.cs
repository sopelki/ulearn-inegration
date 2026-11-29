


using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface IPracticeContextProvider
{
    PracticeContext GetSelectedPracticeContext();
}